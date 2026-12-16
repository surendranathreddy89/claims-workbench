package com.protectyou.claims.common;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.ResolvableType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;

/**
 * Errors are returned as RFC 9457 problem details (application/problem+json).
 * 400 responses get a readable "detail" and, for validation, an "errors" list of {field, message}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // ---------------------------------------------------------------- business errors

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail handleBadRequest(BadRequestException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        return withProperties(ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage()),
                ex.getProperties());
    }

    /**
     * Someone else updated the row between our read and our write (JPA @Version check at flush).
     * Same meaning for the client as a stale version in the request.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The record was changed by someone else. Reload and try again.");
    }

    @ExceptionHandler(UnprocessableEntityException.class)
    public ProblemDetail handleUnprocessable(UnprocessableEntityException ex) {
        return withProperties(ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage()),
                ex.getProperties());
    }

    // ---------------------------------------------------------------- clearer 400s

    /** @Valid @RequestBody failed, e.g. "amount must be greater than 0". */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<Map<String, String>> errors = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.add(error(error.getField(), error.getDefaultMessage()));
        }
        for (ObjectError error : ex.getBindingResult().getGlobalErrors()) {
            errors.add(error(error.getObjectName(), error.getDefaultMessage()));
        }
        return validationProblem(ex, errors, headers, status, request);
    }

    /** Constraints on @RequestParam etc., e.g. "size must be between 1 and 100". */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
                                                                            HttpHeaders headers,
                                                                            HttpStatusCode status,
                                                                            WebRequest request) {
        List<Map<String, String>> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String parameter = result.getMethodParameter().getParameterName();
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                String field = error instanceof FieldError ? ((FieldError) error).getField() : parameter;
                errors.add(error(field, error.getDefaultMessage()));
            }
        }
        return validationProblem(ex, errors, headers, status, request);
    }

    /** Bad query/path value, e.g. status=OPEN -> lists the allowed values. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
                                                        HttpStatusCode status, WebRequest request) {
        String name = ex instanceof MethodArgumentTypeMismatchException
                ? ((MethodArgumentTypeMismatchException) ex).getName()
                : ex.getPropertyName();
        Class<?> enumType = enumType(ex);
        String detail;
        if (enumType != null) {
            detail = "Invalid value '" + invalidEnumValues(ex.getValue(), enumType) + "' for '" + name
                    + "'. Allowed values: " + allowedValues(enumType);
        } else {
            String expected = ex.getRequiredType() == null ? "" : ": expected " + describe(ex.getRequiredType());
            detail = "Invalid value '" + valueText(ex.getValue()) + "' for '" + name + "'" + expected;
        }
        return problem(ex, detail, headers, status, request);
    }

    /** Unreadable JSON body, e.g. "category": "FOO" -> lists the allowed values. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        // Not getMostSpecificCause(): for a bad date that is java.time.DateTimeException,
        // one level below the Jackson exception that knows the field name.
        Throwable cause = firstJacksonCause(ex);
        String detail;
        if (cause instanceof InvalidFormatException) {
            InvalidFormatException invalid = (InvalidFormatException) cause;
            Class<?> target = invalid.getTargetType();
            String field = path(invalid);
            if (target != null && target.isEnum()) {
                detail = "Invalid value '" + invalid.getValue() + "' for '" + field
                        + "'. Allowed values: " + allowedValues(target);
            } else {
                detail = "Invalid value '" + invalid.getValue() + "' for '" + field + "': expected "
                        + describe(target);
            }
        } else if (cause instanceof MismatchedInputException) {
            MismatchedInputException mismatched = (MismatchedInputException) cause;
            detail = "Invalid value for '" + path(mismatched) + "': expected " + describe(mismatched.getTargetType());
        } else if (cause != null) {
            detail = "Malformed JSON request body";
        } else {
            detail = "Request body is missing or not readable";
        }
        return problem(ex, detail, headers, status, request);
    }

    // ---------------------------------------------------------------- helpers

    private ResponseEntity<Object> validationProblem(Exception ex, List<Map<String, String>> errors,
                                                     HttpHeaders headers, HttpStatusCode status,
                                                     WebRequest request) {
        String detail = errors.stream().map(e -> e.get("message")).distinct().collect(Collectors.joining("; "));
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail.isEmpty() ? "Validation failed" : detail);
        body.setProperty("errors", errors);
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    private ResponseEntity<Object> problem(Exception ex, String detail, HttpHeaders headers,
                                           HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(ex, ProblemDetail.forStatusAndDetail(status, detail), headers, status, request);
    }

    /** First Jackson exception in the cause chain, or null (e.g. empty body). */
    private static JsonProcessingException firstJacksonCause(Throwable ex) {
        for (Throwable t = ex; t != null && t.getCause() != t; t = t.getCause()) {
            if (t instanceof JsonProcessingException) {
                return (JsonProcessingException) t;
            }
        }
        return null;
    }

    private static Map<String, String> error(String field, String message) {
        Map<String, String> error = new LinkedHashMap<>();
        error.put("field", field);
        error.put("message", message);
        return error;
    }

    private static ProblemDetail withProperties(ProblemDetail problem, Map<String, Object> properties) {
        properties.forEach(problem::setProperty);
        return problem;
    }

    /** The enum type of the parameter, also for List<SomeEnum> parameters. */
    private static Class<?> enumType(TypeMismatchException ex) {
        Class<?> required = ex.getRequiredType();
        if (required != null && required.isEnum()) {
            return required;
        }
        if (ex instanceof MethodArgumentTypeMismatchException) {
            ResolvableType type = ResolvableType.forMethodParameter(
                    ((MethodArgumentTypeMismatchException) ex).getParameter());
            Class<?> element = type.asCollection().resolveGeneric(0);
            if (element != null && element.isEnum()) {
                return element;
            }
        }
        return null;
    }

    /** For "status=FNOL,OPEN" report only the bad part ("OPEN"). */
    private static String invalidEnumValues(Object value, Class<?> enumType) {
        Set<String> allowed = Arrays.stream(enumType.getEnumConstants())
                .map(constant -> ((Enum<?>) constant).name())
                .collect(Collectors.toSet());
        List<String> invalid = Arrays.stream(valueText(value).split(","))
                .map(String::trim)
                .filter(part -> !allowed.contains(part))
                .collect(Collectors.toList());
        return invalid.isEmpty() ? valueText(value) : String.join(",", invalid);
    }

    private static String allowedValues(Class<?> enumType) {
        return Arrays.stream(enumType.getEnumConstants())
                .map(constant -> ((Enum<?>) constant).name())
                .collect(Collectors.joining(", "));
    }

    private static String valueText(Object value) {
        if (value instanceof String[]) {
            return String.join(",", (String[]) value);
        }
        return String.valueOf(value);
    }

    private static String path(JsonMappingException ex) {
        String path = ex.getPath().stream()
                .map(reference -> reference.getFieldName() != null
                        ? reference.getFieldName()
                        : "[" + reference.getIndex() + "]")
                .collect(Collectors.joining("."));
        return path.isEmpty() ? "body" : path;
    }

    private static String describe(Class<?> type) {
        if (type == null) {
            return "a different type";
        }
        if (type == LocalDate.class) {
            return "a date like 2026-12-16";
        }
        if (Number.class.isAssignableFrom(type) || type.isPrimitive()) {
            return "a number";
        }
        return type.getSimpleName();
    }
}
