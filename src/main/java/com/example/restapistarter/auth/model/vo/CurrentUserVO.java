package com.example.restapistarter.auth.model.vo;

import com.example.restapistarter.web.auth.CurrentUser;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@ApiModel("当前登录用户")
public class CurrentUserVO {

    @ApiModelProperty("用户 ID")
    private Long id;
    @ApiModelProperty("用户名")
    private String username;
    @ApiModelProperty("展示名称")
    private String displayName;

    public static CurrentUserVO from(CurrentUser currentUser) {
        return new CurrentUserVO(
                currentUser.getId(),
                currentUser.getUsername(),
                currentUser.getDisplayName());
    }
}
