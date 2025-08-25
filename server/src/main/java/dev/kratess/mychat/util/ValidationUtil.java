package dev.kratess.mychat.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.util.*;

import jakarta.servlet.ServletContext;

public class ValidationUtil {
    public static <T> T validateAndReturn(HttpServletRequest req, Class<T> clazz, HttpServletResponse res) throws IOException {
        try {
            Constructor<T> constructor = clazz.getDeclaredConstructor(
                    Arrays.stream(clazz.getRecordComponents())
                            .map(RecordComponent::getType)
                            .toArray(Class[]::new)
            );

            Parameter[] params = constructor.getParameters();
            Object[] args = new Object[params.length];

            for (int i = 0; i < params.length; i++) {
                String paramName = params[i].getName();
                String paramValue = req.getParameter(paramName);

                Class<?> paramType = params[i].getType();

                if (paramValue == null) {
                    args[i] = null; // Let null pass; validation will catch missing required params
                } else if (paramType == String.class) {
                    args[i] = paramValue;
                } else if (paramType == Integer.class || paramType == int.class) {
                    try {
                        args[i] = Integer.parseInt(paramValue);
                    } catch (NumberFormatException e) {
                        // Invalid number format - treat as null or handle error
                        args[i] = null;
                    }
                } else if (paramType == Long.class || paramType == long.class) {
                    try {
                        args[i] = Long.parseLong(paramValue);
                    } catch (NumberFormatException e) {
                        args[i] = null;
                    }
                } else if (paramType == Boolean.class || paramType == boolean.class) {
                    args[i] = Boolean.parseBoolean(paramValue);
                } else if (paramType == Double.class || paramType == double.class) {
                    try {
                        args[i] = Double.parseDouble(paramValue);
                    } catch (NumberFormatException e) {
                        args[i] = null;
                    }
                } else if (paramType == UUID.class) {
                    try {
                        args[i] = UUID.fromString(paramValue);
                    } catch (IllegalArgumentException e) {
                        // invalid UUID string, treat as null so validation catches it
                        args[i] = null;
                    }
                } else {
                    // For other types, you can add conversions or throw an error
                    args[i] = null;
                }
            }

            T dto = constructor.newInstance(args);

            ServletContext context = req.getServletContext();
            Validator validator = (Validator) context.getAttribute("validator");
            Set<ConstraintViolation<T>> violations = validator.validate(dto);

            if (!violations.isEmpty()) {
                Map<String, String> errors = new HashMap<>();
                for (ConstraintViolation<T> violation : violations) {
                    errors.put(violation.getPropertyPath().toString(), violation.getMessage());
                }
                ResponseUtil.fail(res, HttpServletResponse.SC_BAD_REQUEST, errors);
                return null;
            }

            return dto;

        } catch (Exception e) {
            e.printStackTrace();
            ResponseUtil.error(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Server error during validation.");
            return null;
        }
    }
}