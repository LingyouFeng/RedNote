package com.redshop.product.biz.exception;

import com.rednote.common.enums.GlobalResultCodeEnum;
import com.rednote.common.exception.BusinessException;
import com.rednote.common.response.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Optional;

/**
 * 商品模块全局异常处理器
 *
 * @author Jason Feng
 * @since 2026-11-29 16:10
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 捕获请求方式不支持异常
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<?> handleHttpRequestMethodNotSupported(HttpServletRequest request,
                                                         HttpRequestMethodNotSupportedException e) {
        log.warn("请求地址'{}'不支持'{}'方法请求！", request.getRequestURI(), e.getMethod());
        return Result.fail(GlobalResultCodeEnum.METHOD_NOT_SUPPORTED);
    }

    /**
     * 捕获请求类型不支持异常
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public Result<?> handleHttpMediaTypeNotSupported(HttpServletRequest request,
                                                     HttpMediaTypeNotSupportedException e) {
        log.warn("请求地址'{}'不支持'{}'类型请求！", request.getRequestURI(), e.getContentType());
        return Result.fail(GlobalResultCodeEnum.METHOD_NOT_SUPPORTED);
    }

    /**
     * 捕获参数校验异常
     * <p>
     * MethodArgumentNotValidException 用于 @RequestBody 入参，
     * BindException 用于查询参数（GET 请求）绑定校验失败。
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<?> handleMethodArgumentNotValidException(HttpServletRequest request, BindException e) {
        BindingResult bindingResult = e.getBindingResult();
        StringBuilder sb = new StringBuilder();

        // 只获取第一个校验不通过的字段，格式为： pageNo页码不能为空, 当前值为null
        Optional.of(bindingResult.getFieldErrors())
                .filter(errors -> !errors.isEmpty())
                .map(errors -> errors.get(0))
                .ifPresent(error ->
                        sb.append(error.getField())
                                .append(error.getDefaultMessage())
                                .append(", 当前值为")
                                .append(error.getRejectedValue())
                );
        String errorMessage = sb.toString();
        log.warn("请求地址'{}'入参校验失败！", request.getRequestURI());
        return Result.fail(GlobalResultCodeEnum.PARAM_ERROR, errorMessage);
    }

    /**
     * 捕获参数校验异常
     */
    @ExceptionHandler({IllegalArgumentException.class})
    public Result<?> handleIllegalArgumentException(HttpServletRequest request, IllegalArgumentException e) {
        log.warn("请求地址'{}'参数校验失败！", request.getRequestURI());
        return Result.fail(GlobalResultCodeEnum.PARAM_ERROR, e.getMessage());
    }

    /**
     * 捕获业务异常
     */
    @ExceptionHandler({BusinessException.class})
    public Result<?> handleBusinessException(HttpServletRequest request, BusinessException e) {
        log.warn("请求地址'{}'业务处理失败！", request.getRequestURI());
        return Result.fail(e);
    }

    /**
     * 捕获兜底异常
     */
    @ExceptionHandler({Exception.class})
    public Result<?> handleException(HttpServletRequest request, Exception e) {
        log.error("请求地址'{}'发生系统异常！", request.getRequestURI(), e);
        return Result.fail(GlobalResultCodeEnum.SYSTEM_ERROR);
    }
}
