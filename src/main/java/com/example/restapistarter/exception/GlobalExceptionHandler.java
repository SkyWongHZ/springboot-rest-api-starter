package com.example.restapistarter.exception;

import com.example.restapistarter.common.BaseStatusCodeEnum;
import com.example.restapistarter.common.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import javax.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BaseException.class)
    public Response<Void> handleBaseException(BaseException exception) {
        log.warn("business exception: code={}, message={}, errorTip={}",
                exception.getCode(), exception.getUserTip(), exception.getErrorTip());
        return Response.fail(exception.getCode(), exception.getUserTip());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Response<Void> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        return Response.fail(BaseStatusCodeEnum.VALIDATION_ERROR.getCode(),
                exception.getBindingResult().getFieldErrors().stream()
                        .findFirst()
                        .map(error -> error.getDefaultMessage())
                        .orElse(BaseStatusCodeEnum.VALIDATION_ERROR.getMessage()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Response<Void> handleConstraintViolation(ConstraintViolationException exception) {
        return Response.fail(BaseStatusCodeEnum.VALIDATION_ERROR.getCode(),
                exception.getConstraintViolations().stream()
                        .findFirst()
                        .map(violation -> violation.getMessage())
                        .orElse(BaseStatusCodeEnum.VALIDATION_ERROR.getMessage()));
    }

    @ExceptionHandler(BindException.class)
    public Response<Void> handleBindException(BindException exception) {
        return Response.fail(BaseStatusCodeEnum.VALIDATION_ERROR.getCode(),
                exception.getBindingResult().getFieldErrors().stream()
                        .findFirst()
                        .map(error -> error.getDefaultMessage())
                        .orElse(BaseStatusCodeEnum.VALIDATION_ERROR.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Response<Void> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return Response.fail(BaseStatusCodeEnum.VALIDATION_ERROR.getCode(), "请求参数类型不正确");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Response<Void> handleUnreadableMessage(HttpMessageNotReadableException exception) {
        return Response.fail(BaseStatusCodeEnum.JSON_PARSE_ERROR);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Response<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception) {
        return Response.fail(BaseStatusCodeEnum.METHOD_NOT_SUPPORTED);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Response<Void> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        log.warn("data integrity violation", exception);
        return Response.fail(BaseStatusCodeEnum.BUSINESS_ERROR.getCode(), "数据已存在或违反数据库约束");
    }

    @ExceptionHandler(Exception.class)
    public Response<Void> handleUnexpectedException(Exception exception) {
        log.error("unexpected exception", exception);
        return Response.fail(BaseStatusCodeEnum.SYSTEM_ERROR);
    }
}
