package com.yeager.yummymap.exception;

import com.yeager.yummymap.dto.api.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.*;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private int priorityFor(String code) {
        if (code == null) {
            return 100;
        }

        switch (code) {
            case "typeMismatch":
                return 0;
            case "NotNull":
            case "NotEmpty":
            case "NotBlank":
                return 1;
            case "Pattern":
                return 2;
            case "Email":
                return 3;
            case "Size":
                return 4;
            case "Min":
            case "Max":
            case "Positive":
            case "Negative":
            case "PositiveOrZero":
            case "NegativeOrZero":
                return 5;
            default:
                return 100;
        }
    }

    private String friendlyMessage(FieldError fieldError, BindingResult bindingResult) {
        String[] codes = fieldError.getCodes();
        boolean isTypeMismatch = false;

        if (codes != null) {
            for (String code : codes) {
                if (code != null && code.startsWith("typeMismatch")) {
                    isTypeMismatch = true;
                    break;
                }
            }
        }
        if (!isTypeMismatch) {
            return fieldError.getDefaultMessage();
        }

        Class<?> requiredType = bindingResult.getFieldType(fieldError.getField());
        Object bad = fieldError.getRejectedValue();

        if (requiredType != null && requiredType.isEnum()) {
            String expected = Arrays.stream(requiredType.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            return "Недопустимое значение '" + bad + "'. Допустимые значения: " + expected + ".";
        } else {
            String expected = (requiredType != null) ? requiredType.getSimpleName() : "unknown";
            return "Недопустимое значение '" + bad + "'. Ожидается тип: " + expected + ".";
        }
    }

    private Map<String, List<String>> bestMessages(BindingResult bindingResult) {
        Map<String, String> bestMessageByField = new LinkedHashMap<>();
        Map<String, Integer> bestPriorityByField = new HashMap<>();

        List<FieldError> fieldErrors = bindingResult.getFieldErrors();

        for (FieldError fieldError : fieldErrors) {
            String field = fieldError.getField();
            String code = fieldError.getCode();
            String message = friendlyMessage(fieldError, bindingResult);

            int priority = priorityFor(code);

            Integer current = bestPriorityByField.get(field);

            if (current == null || priority < current) {
                bestPriorityByField.put(field, priority);
                bestMessageByField.put(field, message);
            }
        }

        Map<String, List<String>> errors = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : bestMessageByField.entrySet()) {
            List<String> messages = new ArrayList<>();
            messages.add(entry.getValue());
            errors.put(entry.getKey(), messages);
        }

        return errors;
    }

    /* @ModelAttribute */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiErrorResponse> handleBind(BindException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage("Найдены ошибки валидации.");
        body.setErrors(bestMessages(exception.getBindingResult()));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /* @RequestBody */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage("Найдены ошибки валидации.");
        body.setErrors(bestMessages(exception.getBindingResult()));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(HandlerMethodValidationException exception) {
        Map<String, List<String>> errors = new LinkedHashMap<>();

        for (ParameterValidationResult result : exception.getParameterValidationResults()) {
            MethodParameter methodParameter = result.getMethodParameter();
            String name = (methodParameter != null && methodParameter.getParameterName() != null) ? methodParameter.getParameterName() : "request";

            List<String> messages = new ArrayList<>();
            for (MessageSourceResolvable resolvable : result.getResolvableErrors()) {
                String message = resolvable.getDefaultMessage();
                if (message != null) {
                    messages.add(message);
                }
            }

            List<String> existing = errors.get(name);
            if (existing == null) {
                errors.put(name, messages);
            } else {
                existing.addAll(messages);
            }
        }

        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage("Найдены ошибки валидации.");
        body.setErrors(errors);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /* Convert type error */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        String field = exception.getName();
        Object value = exception.getValue();
        String expected = exception.getRequiredType() != null && exception.getRequiredType().isEnum()
                ? Arrays.stream(exception.getRequiredType().getEnumConstants()).map(Object::toString).collect(Collectors.joining(", "))
                : (exception.getRequiredType() != null ? exception.getRequiredType().getSimpleName() : "ожидаемый тип");
        String message = (exception.getRequiredType() != null && exception.getRequiredType().isEnum())
                ? "Недопустимое значение '" + value + "'. Допустимые значения: " + expected + "."
                : "Недопустимое значение '" + value + "'. Ожидается тип: " + expected + ".";

        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage("Найдены ошибки валидации.");
        body.setErrors(Map.of(field, List.of(message)));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /* No required param */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParam(MissingServletRequestParameterException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage("Найдены ошибки валидации.");
        body.setErrors(Map.of(exception.getParameterName(), List.of("Обязательный параметр отсутствует.")));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /* Invalid JSON */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleNotReadable(HttpMessageNotReadableException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage("Некорректный JSON в запросе.");

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /* SQL constraints */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException exception) {
        Map<String, List<String>> errors = new LinkedHashMap<>();

        for (ConstraintViolation<?> violation : exception.getConstraintViolations()) {
            String path = violation.getPropertyPath().toString();
            String message = violation.getMessage();

            if (!errors.containsKey(path)) {
                List<String> messages = new ArrayList<>();

                messages.add(message);

                errors.put(path, messages);
            }
        }

        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage("Найдены ошибки валидации.");
        body.setErrors(errors);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleBadRequest(BadRequestException exception, HttpServletRequest request) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setMessage(exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /* 401 unauthorized */
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(UnauthorizedException exception, HttpServletRequest request) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.UNAUTHORIZED.value());
        body.setMessage(exception.getMessage());

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    /* 404 not found */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(NotFoundException exception, HttpServletRequest request) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.NOT_FOUND.value());
        body.setMessage(exception.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoHandler(NoHandlerFoundException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.NOT_FOUND.value());
        body.setMessage("Ресурс не найден.");

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoStatic(NoResourceFoundException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.NOT_FOUND.value());
        body.setMessage("Ресурс не найден.");

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    /* 409 conflict */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(ConflictException exception, HttpServletRequest request) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.CONFLICT.value());
        body.setMessage(exception.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /* external api */
    @ExceptionHandler(ExternalNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleExternal404(ExternalNotFoundException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.NOT_FOUND.value());
        body.setMessage(exception.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(ExternalUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleExternalTimeout(ExternalUnavailableException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.GATEWAY_TIMEOUT.value());
        body.setMessage(exception.getMessage());

        return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT).body(body);
    }

    @ExceptionHandler(ExternalClientException.class)
    public ResponseEntity<ApiErrorResponse> handleExternalClient(ExternalClientException exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.BAD_GATEWAY.value());
        body.setMessage(exception.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }

    /* 500 any */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleAnyException(Exception exception) {
        ApiErrorResponse body = new ApiErrorResponse();

        body.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.setMessage("Непредвиденная ошибка сервера.");

        System.out.println(exception.getMessage());

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}
