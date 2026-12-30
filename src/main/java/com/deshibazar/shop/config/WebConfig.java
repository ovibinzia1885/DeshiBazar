package com.deshibazar.shop.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;

/** Serves uploaded images and the built frontend. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ShopProperties properties;

    public WebConfig(ShopProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String folder = Path.of(properties.uploadDir()).toAbsolutePath().normalize().toUri().toString();
        // These file names are never used again for other content.
        CacheControl forever = CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable();
        registry.addResourceHandler("/uploads/**").addResourceLocations(folder.endsWith("/") ? folder : folder + "/")
                .setCacheControl(forever);
        registry.addResourceHandler("/assets/**").addResourceLocations("classpath:/static/assets/").setCacheControl(forever);
        registry.addResourceHandler("/**").addResourceLocations("classpath:/static/").setCacheControl(CacheControl.noCache())
                .resourceChain(false).addResolver(new FrontendResolver());
    }

    /** The frontend decides what to show for addresses such as /product/5, so they all get index.html. */
    private static final class FrontendResolver extends PathResourceResolver {
        @Override
        protected Resource getResource(String path, Resource location) throws IOException {
            Resource file = path.isEmpty() ? null : super.getResource(path, location);
            if (file != null) {
                return file;
            }
            boolean page = !path.startsWith("api/") && !path.substring(path.lastIndexOf('/') + 1).contains(".");
            return page ? super.getResource("index.html", location) : null;
        }
    }
}
