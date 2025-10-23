package com.verizon.nexus.mep.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectMain {

    private Long seqid;
    private String projectTypeId;
    private String projectTitle;
    private String vsapSiteCode;
    private String vsapProjectId;
    private String projectId;
    private Timestamp originationDate;
    private BigDecimal totalCdol;
    private BigDecimal totalXdol;
    private BigDecimal totalMdol;
    private BigDecimal totalRdol;
    private BigDecimal grandTot;
    private Integer versionNum;
    private Integer projectStatusId;
    private Timestamp commitTimestamp;
}
