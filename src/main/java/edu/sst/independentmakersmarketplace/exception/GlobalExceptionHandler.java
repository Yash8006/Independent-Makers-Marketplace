package edu.sst.independentmakersmarketplace.exception;

import edu.sst.independentmakersmarketplace.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @InitBinder("tag")
    void trimSearchTag(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(false));
    }

    @ExceptionHandler(SellerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSellerProfileNotFound(
            SellerProfileNotFoundException ex, HttpServletRequest request) {
        return error(request, 404, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProductNotFound(
            ProductNotFoundException ex, HttpServletRequest request) {
        return error(request, 404, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(DuplicateSellerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateSellerProfileEmail(
            DuplicateSellerProfileEmailException ex, HttpServletRequest request) {
        return error(request, 409, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException ex, HttpServletRequest request) {
        return error(request, 400, "Invalid request", Map.of(ex.getField(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError field : ex.getFieldErrors()) {
            errors.putIfAbsent(field.getField(), field.getDefaultMessage());
        }
        return error(request, 400, "Invalid request body", errors);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof ConstraintViolationException constraints) {
            for (var violation : constraints.getConstraintViolations()) {
                String path = violation.getPropertyPath().toString();
                errors.put(path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
            }
        } else if (ex instanceof HandlerMethodValidationException validation) {
            for (var result : validation.getParameterValidationResults()) {
                String parameter = result.getMethodParameter().getParameterName();
                for (var issue : result.getResolvableErrors()) {
                    String name = issue instanceof FieldError field ? field.getField() : parameter;
                    errors.putIfAbsent(name, issue.getDefaultMessage());
                }
            }
        }
        return error(request, 400, "Invalid request parameters", errors);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof MissingServletRequestParameterException missing) {
            errors.put(missing.getParameterName(), "Required parameter is missing");
        } else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            errors.put(mismatch.getName(), "Invalid parameter type");
        } else if (ex.getCause() instanceof JacksonException json && !json.getPath().isEmpty()) {
            String field = json.getPath().get(0).getPropertyName();
            if (field != null) {
                errors.put(field, "Invalid or null value");
            }
        }
        return error(request, 400, "Malformed request", errors);
    }

    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class, NoResourceFoundException.class, ErrorResponseException.class})
    public ResponseEntity<ErrorResponse> handleHttpError(Exception ex, HttpServletRequest request) {
        var failure = (org.springframework.web.ErrorResponse) ex;
        int status = failure.getStatusCode().value();
        return ResponseEntity.status(status).headers(failure.getHeaders()).body(
                new ErrorResponse(status, HttpStatus.valueOf(status).getReasonPhrase(), request.getRequestURI(), Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        log.error("Unexpected failure at {}", request.getRequestURI(), ex);
        return error(request, 500, "Internal server error", Map.of());
    }

    private ResponseEntity<ErrorResponse> error(HttpServletRequest request, int status,
            String message, Map<String, String> errors) {
        return ResponseEntity.status(status).body(new ErrorResponse(status, message, request.getRequestURI(), errors));
    }
}
