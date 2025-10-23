package com.verizon.nexus.mep.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VsapExpo {

    private String ebeln;
    private String ebelp;
    private Timestamp aedat;
    private String txz01;
    private BigDecimal menge;
    private BigDecimal meins;
    private BigDecimal netpr;
    private String brtwr;
    private String emlif;
    private String adrn2;
}
