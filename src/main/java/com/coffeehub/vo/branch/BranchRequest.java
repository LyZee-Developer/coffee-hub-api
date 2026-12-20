package com.coffeehub.vo.branch;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.util.StringUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class BranchRequest {

    @NotBlank(message = BranchConstant.CODE_REQUIRED)
    @Size(max = 20, message = BranchConstant.TOO_LONG)
    @Pattern(regexp = BranchConstant.CODE_REGEX, message = BranchConstant.CODE_INVALID)
    private String code;

    @NotBlank(message = BranchConstant.NAME_REQUIRED)
    @Size(max = 150, message = BranchConstant.TOO_LONG)
    private String name;

    @Size(max = 150, message = BranchConstant.TOO_LONG)
    private String nameEn;

    @Size(max = 32, message = BranchConstant.TOO_LONG)
    private String phone;

    @Size(max = 255, message = BranchConstant.TOO_LONG)
    private String address;

    @Size(max = 100, message = BranchConstant.TOO_LONG)
    private String city;

    public void setCode(String code) {
        this.code = StringUtils.stripToNull(code);
    }

    public void setName(String name) {
        this.name = StringUtils.stripToNull(name);
    }

    public void setNameEn(String nameEn) {
        this.nameEn = StringUtils.stripToNull(nameEn);
    }

    public void setPhone(String phone) {
        this.phone = StringUtils.stripToNull(phone);
    }

    public void setAddress(String address) {
        this.address = StringUtils.stripToNull(address);
    }

    public void setCity(String city) {
        this.city = StringUtils.stripToNull(city);
    }
}
