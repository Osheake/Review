package com.osheake.review.config;

import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.apache.commons.io.FilenameUtils;
import java.io.File;
import java.util.Arrays;
import java.util.UUID;

/**
 * 智能图片压缩工具类
 * 根据图片特性选择最佳压缩方案，在保证视觉质量的同时减小文件大小
 */
public class CustomZIP {

    static {
        try {
            // 加载OpenCV本地库
            System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
        } catch (UnsatisfiedLinkError e) {
            System.err.println("OpenCV本地库加载失败: " + e.getMessage());
            throw e;
        }
    }

    /**
     * 智能压缩 - 根据图片特性选择最佳压缩方案
     * @param originalFile 原始图片文件
     * @return 压缩后的文件路径
     */
    public static String compressImage(File originalFile) {
        try {
            // 分析图片类型和特性
            ImageInfo imageInfo = analyzeImage(originalFile);

            // 根据图片特性选择最佳压缩策略
            String compressedPath = selectBestCompression(originalFile, imageInfo);

            // 验证压缩效果，如果压缩后文件反而更大，返回原文件
            File compressedFile = new File(compressedPath);
            if (compressedFile.exists() && compressedFile.length() >= originalFile.length()) {
                System.out.println("压缩效果不理想，返回原文件");
                compressedFile.delete(); // 删除压缩文件
                return originalFile.getAbsolutePath();
            }

            return compressedPath;

        } catch (Exception e) {
            throw new RuntimeException("图片压缩失败: " + e.getMessage(), e);
        }
    }

    /**
     * 分析图片特性
     */
    private static ImageInfo analyzeImage(File imageFile) {
        // 使用OpenCV读取图片，IMREAD_UNCHANGED参数保持图片的原始格式和通道数
        Mat image = Imgcodecs.imread(imageFile.getAbsolutePath(), Imgcodecs.IMREAD_UNCHANGED);
        ImageInfo info = new ImageInfo();

        try {
            // 获取图片的基本信息
            info.width = image.cols();
            info.height = image.rows();
            info.channels = image.channels();
            info.fileSize = imageFile.length();
            info.fileType = FilenameUtils.getExtension(imageFile.getName()).toLowerCase();

            // 分析图片内容特性，用于选择最佳压缩策略
            analyzeImageCharacteristics(image, info);
        } finally {
            // 释放Mat对象，避免内存泄漏
            image.release();
        }

        return info;
    }

    /**
     * 分析图片内容特性
     */
    private static void analyzeImageCharacteristics(Mat image, ImageInfo info) {
        // 计算颜色复杂度（简单方法）
        Mat gray = new Mat();
        if (info.channels > 1) {
            // 将BGR图像转换为灰度图像，用于计算熵值
            Imgproc.cvtColor(image, gray, Imgproc.COLOR_BGR2GRAY);
        } else {
            // 单通道图像，直接复制
            image.copyTo(gray);
        }

        // 计算图像熵（复杂度指标）
        Mat hist = new Mat();

        // 计算灰度图像的直方图，用于分析图像的复杂度和纹理特征
        Imgproc.calcHist(
                // 输入图像列表，传入需要计算直方图的图像
                Arrays.asList(gray),
                // 指定用于计算直方图的通道索引，0表示第一个通道
                new MatOfInt(0),
                // 掩码图像，空Mat表示计算整个图像
                new Mat(),
                // 输出参数，存储计算得到的直方图数据
                hist,
                // 直方图的箱数，256表示将灰度值0-255分为256个区间统计
                new MatOfInt(256),
                // 直方图的取值范围，0到256覆盖完整灰度值范围
                new MatOfFloat(0, 256)
        );

        // 计算图像的熵值，熵值越高表示图像越复杂
        double entropy = 0;
        for (int i = 0; i < hist.rows(); i++) {
            // 计算概率，hist.get(i, 0)[0]获取第i个bin的像素数量
            double prob = hist.get(i, 0)[0] / (info.width * info.height);
            if (prob > 0) {
                // 计算熵值，-prob * (Math.log(prob) / Math.log(2))表示每个灰度值的信息熵
                entropy -= prob * (Math.log(prob) / Math.log(2));
            }
        }

        info.entropy = entropy;
        // 高熵值表示复杂图像，需要不同的压缩策略
        info.isComplex = entropy > 6.0;

        // 释放临时Mat对象
        gray.release();
        hist.release();
    }

    /**
     * 选择最佳压缩策略
     */
    private static String selectBestCompression(File originalFile, ImageInfo info) {
        // 根据图片特性和格式选择最佳压缩方法
        String fileType = info.fileType.toLowerCase();

        if ("jpg".equals(fileType) || "jpeg".equals(fileType)) {
            // JPG格式：使用有损压缩优化
            return compressJpegOptimized(originalFile);
        } else if ("png".equals(fileType)) {
            // PNG格式：根据复杂度选择压缩策略
            if (info.isComplex) {
                // 复杂PNG图像：尝试WebP有损压缩
                return compressWebPLossy(originalFile, 80);
            } else {
                // 简单PNG图像：PNG优化压缩
                return compressPNGOptimized(originalFile);
            }
        } else if ("webp".equals(fileType)) {
            // WebP格式：重新压缩优化
            return recompressWebP(originalFile);
        } else {
            // 其他格式：尝试多种压缩方法
            return tryMultipleCompressions(originalFile);
        }
    }

    /**
     * JPG优化压缩 - 智能质量调节
     */
    private static String compressJpegOptimized(File originalFile) {
        // 读取原始图片
        Mat image = Imgcodecs.imread(originalFile.getAbsolutePath());
        if (image.empty()) {
            throw new RuntimeException("无法读取图片文件: " + originalFile.getAbsolutePath());
        }

        try {
            String bestPath = null;
            long bestSize = Long.MAX_VALUE;
            long originalSize = originalFile.length();

            // 尝试不同的质量参数，从高到低测试
            for (int quality = 90; quality >= 60; quality -= 10) {
                // 设置JPG压缩参数：质量、优化标志、渐进式编码
                MatOfInt compressionParams = new MatOfInt(
                        Imgcodecs.IMWRITE_JPEG_QUALITY, quality,
                        Imgcodecs.IMWRITE_JPEG_OPTIMIZE, 1,
                        Imgcodecs.IMWRITE_JPEG_PROGRESSIVE, 1
                );

                String tempPath = getTempFilePath("jpg");
                boolean success = Imgcodecs.imwrite(tempPath, image, compressionParams);

                if (success) {
                    long tempSize = new File(tempPath).length();
                    // 选择文件最小且小于原文件的结果
                    if (tempSize < bestSize && tempSize < originalSize) {
                        if (bestPath != null) {
                            new File(bestPath).delete(); // 删除之前的临时文件
                        }
                        bestPath = tempPath;
                        bestSize = tempSize;
                    } else {
                        new File(tempPath).delete(); // 删除不理想的文件
                    }
                }
            }

            // 如果没有找到更好的压缩结果，返回原文件路径
            return bestPath != null ? bestPath : originalFile.getAbsolutePath();

        } finally {
            image.release();
        }
    }

    /**
     * WebP有损压缩 - 平衡质量和文件大小
     */
    private static String compressWebPLossy(File originalFile, int quality) {
        Mat image = Imgcodecs.imread(originalFile.getAbsolutePath());
        if (image.empty()) {
            throw new RuntimeException("无法读取图片文件: " + originalFile.getAbsolutePath());
        }

        try {
            // 设置WebP压缩参数，使用有损压缩
            MatOfInt compressionParams = new MatOfInt(
                    Imgcodecs.IMWRITE_WEBP_QUALITY, quality
            );

            String outputPath = getTempFilePath("webp");
            boolean success = Imgcodecs.imwrite(outputPath, image, compressionParams);

            if (!success) {
                throw new RuntimeException("WebP有损压缩失败");
            }

            return outputPath;

        } finally {
            image.release();
        }
    }

    /**
     * WebP无损压缩 - 保持100%质量
     */
    private static String compressWebPLossless(File originalFile) {
        Mat image = Imgcodecs.imread(originalFile.getAbsolutePath(), Imgcodecs.IMREAD_UNCHANGED);

        try {
            // 设置WebP无损压缩参数
            MatOfInt compressionParams = new MatOfInt(
                    Imgcodecs.IMWRITE_WEBP_QUALITY, 100  // 100 = 无损
            );

            String outputPath = getTempFilePath("webp");
            boolean success = Imgcodecs.imwrite(outputPath, image, compressionParams);

            if (!success) {
                throw new RuntimeException("WebP无损压缩失败");
            }

            return outputPath;

        } finally {
            image.release();
        }
    }

    /**
     * PNG优化压缩 - 智能选择压缩级别
     */
    private static String compressPNGOptimized(File originalFile) {
        Mat image = Imgcodecs.imread(originalFile.getAbsolutePath(), Imgcodecs.IMREAD_UNCHANGED);
        if (image.empty()) {
            throw new RuntimeException("无法读取图片文件: " + originalFile.getAbsolutePath());
        }

        try {
            String bestPath = null;
            long bestSize = Long.MAX_VALUE;
            long originalSize = originalFile.length();

            // 尝试不同的压缩级别，找到最佳平衡点
            for (int level = 1; level <= 9; level += 2) { // 测试1,3,5,7,9级别
                MatOfInt compressionParams = new MatOfInt(
                        Imgcodecs.IMWRITE_PNG_COMPRESSION, level
                );

                String tempPath = getTempFilePath("png");
                boolean success = Imgcodecs.imwrite(tempPath, image, compressionParams);

                if (success) {
                    long tempSize = new File(tempPath).length();
                    // 选择文件最小且小于原文件的结果
                    if (tempSize < bestSize && tempSize < originalSize) {
                        if (bestPath != null) {
                            new File(bestPath).delete(); // 删除之前的临时文件
                        }
                        bestPath = tempPath;
                        bestSize = tempSize;
                    } else {
                        new File(tempPath).delete(); // 删除不理想的文件
                    }
                }
            }

            // 如果没有找到更好的压缩结果，返回原文件路径
            return bestPath != null ? bestPath : originalFile.getAbsolutePath();

        } finally {
            image.release();
        }
    }

    /**
     * WebP重新压缩 - 优化已压缩的WebP文件
     */
    private static String recompressWebP(File originalFile) {
        Mat image = Imgcodecs.imread(originalFile.getAbsolutePath());
        if (image.empty()) {
            throw new RuntimeException("无法读取图片文件: " + originalFile.getAbsolutePath());
        }

        try {
            String bestPath = null;
            long bestSize = Long.MAX_VALUE;
            long originalSize = originalFile.length();

            // 尝试不同的WebP质量设置
            for (int quality = 90; quality >= 60; quality -= 10) {
                MatOfInt compressionParams = new MatOfInt(
                        Imgcodecs.IMWRITE_WEBP_QUALITY, quality
                );

                String tempPath = getTempFilePath("webp");
                boolean success = Imgcodecs.imwrite(tempPath, image, compressionParams);

                if (success) {
                    long tempSize = new File(tempPath).length();
                    // 选择文件最小且小于原文件的结果
                    if (tempSize < bestSize && tempSize < originalSize) {
                        if (bestPath != null) {
                            new File(bestPath).delete();
                        }
                        bestPath = tempPath;
                        bestSize = tempSize;
                    } else {
                        new File(tempPath).delete();
                    }
                }
            }

            return bestPath != null ? bestPath : originalFile.getAbsolutePath();

        } finally {
            image.release();
        }
    }

    /**
     * 尝试多种压缩方法 - 选择最佳结果
     */
    private static String tryMultipleCompressions(File originalFile) {
        // 尝试JPG压缩
        String jpgPath = compressJpegOptimized(originalFile);
        File jpgFile = new File(jpgPath);

        // 尝试WebP有损压缩
        String webpPath = compressWebPLossy(originalFile, 80);
        File webpFile = new File(webpPath);

        // 尝试PNG压缩
        String pngPath = compressPNGOptimized(originalFile);
        File pngFile = new File(pngPath);

        // 选择文件最小的那个，且要小于原文件
        long originalSize = originalFile.length();
        String bestPath = originalFile.getAbsolutePath();
        long bestSize = originalSize;

        // 比较各个压缩结果
        if (jpgFile.exists() && jpgFile.length() < bestSize) {
            bestPath = jpgPath;
            bestSize = jpgFile.length();
        }
        if (webpFile.exists() && webpFile.length() < bestSize) {
            // 删除之前的最佳文件
            if (!bestPath.equals(originalFile.getAbsolutePath())) {
                new File(bestPath).delete();
            }
            bestPath = webpPath;
            bestSize = webpFile.length();
        }
        if (pngFile.exists() && pngFile.length() < bestSize) {
            if (!bestPath.equals(originalFile.getAbsolutePath())) {
                new File(bestPath).delete();
            }
            bestPath = pngPath;
            bestSize = pngFile.length();
        }

        // 删除未被选中的临时文件
        if (!bestPath.equals(jpgPath) && jpgFile.exists()) {
            jpgFile.delete();
        }
        if (!bestPath.equals(webpPath) && webpFile.exists()) {
            webpFile.delete();
        }
        if (!bestPath.equals(pngPath) && pngFile.exists()) {
            pngFile.delete();
        }

        return bestPath;
    }

    /**
     * 解压/恢复图片 - 转换为标准格式
     */
    public static String decompressImage(File compressedFile) {
        // 将压缩后的图片转换为PNG格式，确保兼容性
        return convertToFormat(compressedFile, "png");
    }

    /**
     * 格式转换（保持高质量）
     */
    private static String convertToFormat(File imageFile, String format) {
        Mat image = Imgcodecs.imread(imageFile.getAbsolutePath(), Imgcodecs.IMREAD_UNCHANGED);
        if (image.empty()) {
            throw new RuntimeException("无法读取图片文件: " + imageFile.getAbsolutePath());
        }

        try {
            String outputPath = getTempFilePath(format);

            MatOfInt params = new MatOfInt();
            if ("png".equals(format)) {
                // PNG格式使用最高压缩级别
                params = new MatOfInt(Imgcodecs.IMWRITE_PNG_COMPRESSION, 9);
            } else if ("webp".equals(format)) {
                // WebP格式使用高质量
                params = new MatOfInt(Imgcodecs.IMWRITE_WEBP_QUALITY, 95);
            } else if ("jpg".equals(format) || "jpeg".equals(format)) {
                // JPG格式使用高质量
                params = new MatOfInt(Imgcodecs.IMWRITE_JPEG_QUALITY, 90);
            }

            boolean success = Imgcodecs.imwrite(outputPath, image, params);
            if (!success) {
                throw new RuntimeException("格式转换失败");
            }

            return outputPath;

        } finally {
            image.release();
        }
    }

    /**
     * 验证压缩前后图片视觉质量相似度
     */
    public static boolean verifyIntegrity(File originalFile, File compressedFile) {
        try {
            Mat original = Imgcodecs.imread(originalFile.getAbsolutePath(), Imgcodecs.IMREAD_UNCHANGED);
            Mat compressed = Imgcodecs.imread(compressedFile.getAbsolutePath(), Imgcodecs.IMREAD_UNCHANGED);

            Mat diff = null;
            try {
                // 检查尺寸和类型是否相同
                if (!original.size().equals(compressed.size()) || original.type() != compressed.type()) {
                    return false;
                }

                // 计算PSNR（峰值信噪比）来评估视觉质量
                Mat diffSquared = new Mat();
                Core.absdiff(original, compressed, diff);
                Core.pow(diff, 2, diffSquared);

                Scalar mseScalar = Core.mean(diffSquared);
                double mse = mseScalar.val[0];

                if (mse == 0) {
                    return true; // 完全相同
                }

                double psnr = 10.0 * Math.log10(255.0 * 255.0 / mse);

                // PSNR大于30dB通常认为视觉质量可接受
                return psnr > 30.0;

            } finally {
                original.release();
                compressed.release();
                if (diff != null) diff.release();
            }

        } catch (Exception e) {
            throw new RuntimeException("完整性验证失败: " + e.getMessage(), e);
        }
    }

    /**
     * 生成临时文件路径
     * File.separator 为系统文件分隔符
     * UUID.randomUUID() 为随机生成文件名
     * extension 为文件扩展名
     */
    private static String getTempFilePath(String extension) {
        return "D:" + File.separator
                + "image"
                + File.separator
                + UUID.randomUUID()
                + "." + extension;
    }

    /**
     * 图片信息类 - 存储图片分析结果
     */
    static class ImageInfo {
        // 图片宽度（像素）
        int width;
        // 图片高度（像素）
        int height;
        // 通道数（3=RGB, 4=RGBA）
        int channels;
        // 文件大小（字节）
        long fileSize;
        // 文件类型（扩展名）
        String fileType;
        // 信息熵（图像复杂度指标）
        double entropy;
        // 是否为复杂图像
        boolean isComplex;
    }
}