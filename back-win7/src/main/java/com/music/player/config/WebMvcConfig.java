package com.music.player.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final String storageRoot;
    private final String publicPath;
    private final ThreadPoolTaskExecutor mvcAsyncExecutor;

    public WebMvcConfig(@Value("${music.storage.root:./storage}") String storageRoot,
                        @Value("${music.storage.public-path:/files}") String publicPath,
                        @Qualifier("mvcAsyncExecutor") ThreadPoolTaskExecutor mvcAsyncExecutor) {
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
        this.mvcAsyncExecutor = mvcAsyncExecutor;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(storageRoot).toAbsolutePath().normalize();
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        String path = publicPath.startsWith("/") ? publicPath : "/" + publicPath;
        if (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        registry.addResourceHandler(path + "/**").addResourceLocations(location);
    }

    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        configurer.setTaskExecutor(mvcAsyncExecutor);
        configurer.setDefaultTimeout(300000L);
    }
}
