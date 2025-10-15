package com.osheake.review.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Revicew implements Serializable {
    private Integer id;
    private Boolean status;
    private String address;
    private LocalDate createData;
    private LocalDate updateData;
}
