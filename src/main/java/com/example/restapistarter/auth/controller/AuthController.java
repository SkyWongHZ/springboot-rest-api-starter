package com.example.restapistarter.auth.controller;

import com.example.restapistarter.auth.model.form.LoginForm;
import com.example.restapistarter.auth.model.vo.CurrentUserVO;
import com.example.restapistarter.auth.model.vo.LoginVO;
import com.example.restapistarter.auth.service.AuthService;
import com.example.restapistarter.common.Response;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@Api(tags = "登录鉴权")
@Validated
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @ApiOperation("账号登录")
    @PostMapping("/login")
    public Response<LoginVO> login(
            @Valid @RequestBody LoginForm form,
            HttpServletRequest request) {
        return Response.success(authService.login(form, request.getRemoteAddr()));
    }

    @ApiOperation("查询当前用户")
    @GetMapping("/me")
    public Response<CurrentUserVO> currentUser() {
        return Response.success(authService.currentUser());
    }

    @ApiOperation("退出登录")
    @PostMapping("/logout")
    public Response<Boolean> logout() {
        return Response.success(authService.logout());
    }
}
