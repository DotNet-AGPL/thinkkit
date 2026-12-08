package com.thinkkit.config;

import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.BeanNameGenerator;

public class FullQualifiedBeanNameGenerator implements BeanNameGenerator {

    @Override
    public String generateBeanName(BeanDefinition definition, BeanDefinitionRegistry registry) {
        var className = definition.getBeanClassName();
        if (className == null || className.isEmpty()) {
            throw new IllegalArgumentException("Bean class name must not be null");
        }
        return className.replace('.', '_');
    }
}
