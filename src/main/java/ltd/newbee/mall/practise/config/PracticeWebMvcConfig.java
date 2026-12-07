package ltd.newbee.mall.practise.config;

import ltd.newbee.mall.practise.interceptor.PracticeLoginInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class PracticeWebMvcConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new PracticeLoginInterceptor())
                .addPathPatterns("/practice/protected/**")
                .excludePathPatterns("/practice/login");
    }
}
