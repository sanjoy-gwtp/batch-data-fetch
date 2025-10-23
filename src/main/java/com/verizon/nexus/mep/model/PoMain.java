package com.verizon.nexus.mep.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.sql.Timestamp;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PoMain {

    private String poNum;
    private String teoNum;
    private String vendCode;
    private String poStatus;
    private Timestamp poIssueDate;
}
