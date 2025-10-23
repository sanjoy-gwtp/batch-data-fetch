package com.verizon.nexus.mep.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NsapRseg {

    private String belnr;
    private String gjahr;
    private String buzei;
    private String ebeln;
    private String ebelp;
    private BigDecimal wrbtr;
    private String shkzg;
    private BigDecimal menge;
    private String bstme;
}
