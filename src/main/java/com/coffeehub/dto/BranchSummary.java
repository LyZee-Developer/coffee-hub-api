package com.coffeehub.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BranchSummary {

    private Long id;
    private String code;
    private String name;
    private String nameEn;
}
