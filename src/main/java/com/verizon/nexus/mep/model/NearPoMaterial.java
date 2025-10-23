package com.verizon.nexus.mep.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NearPoMaterial {

    private String ponumber;
    private String item;
    private String material;
    private String description;
    private BigDecimal quantity;
    private String bunit;
    private BigDecimal orderquantity;
    private String wbselement;
}
