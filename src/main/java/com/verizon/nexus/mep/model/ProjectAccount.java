package com.verizon.nexus.mep.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectAccount {

    private Long seqid;
    private String vsapSiteCode;
    private String prjCode;
    private String year;
    private String wbsElement;
}
