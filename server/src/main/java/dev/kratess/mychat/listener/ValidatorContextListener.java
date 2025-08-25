package dev.kratess.mychat.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@WebListener
public class ValidatorContextListener implements ServletContextListener {

    private ValidatorFactory validatorFactory;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        Validator validator = validatorFactory.getValidator();
        // Save validator in context attribute to share
        sce.getServletContext().setAttribute("validator", validator);
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }
}