package com.example.restapistarter.auth.model.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@ApiModel("登录结果")
public class LoginVO {

    @ApiModelProperty("鉴权令牌")
    private String token;
    @ApiModelProperty("用户 ID")
    private Long userId;
    @ApiModelProperty("用户名")
    private String username;
    @ApiModelProperty("展示名称")
    private String displayName;
    @ApiModelProperty("令牌过期时间")
    private LocalDateTime expiresAt;
}
