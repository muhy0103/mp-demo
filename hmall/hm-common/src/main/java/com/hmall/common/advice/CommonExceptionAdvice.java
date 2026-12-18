package com.hmall.common.advice;

import com.hmall.common.domain.R;
import com.hmall.common.exception.CommonException;
import com.hmall.common.exception.DbException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 统一异常处理，返回 {@link R} 结构
 */
@Slf4j
@RestControllerAdvice
public class CommonExceptionAdvice {

    @ExceptionHandler(DbException.class)
    public Object handleDbException(DbException e) {
        log.error("数据库异常", e);
        return ResponseEntity.status(e.getCode()).body(R.error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(CommonException.class)
    public Object handleCommonException(CommonException e) {
        log.warn("业务异常：{}", e.getMessage());
        return ResponseEntity.status(e.getCode()).body(R.error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Object handleValidationException(Exception e) {
        String msg = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException) {
            FieldError fieldError = ((MethodArgumentNotValidException) e).getBindingResult().getFieldError();
            if (fieldError != null) {
                msg = fieldError.getDefaultMessage();
            }
        } else if (e instanceof BindException) {
            FieldError fieldError = ((BindException) e).getBindingResult().getFieldError();
            if (fieldError != null) {
                msg = fieldError.getDefaultMessage();
            }
        }
        log.warn("参数校验失败：{}", msg);
        return ResponseEntity.badRequest().body(R.error(400, msg));
    }

    @ExceptionHandler(Exception.class)
    public Object handleException(Exception e) {
        log.error("未知异常", e);
        return ResponseEntity.internalServerError().body(R.error(500, "服务器内部错误"));
    }
}
