package ltd.newbee.mall.practise.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class LogAspect {

    private static final Logger log = LoggerFactory.getLogger(LogAspect.class);

    @Pointcut("execution(* ltd.newbee.mall.practise.controller..*.*(..))")
    public void pointcut() {
    }

    @Around("pointcut()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        String methodName = pjp.getSignature().toShortString();
        log.info("【AOP前置】方法：{}，参数：{}", methodName, pjp.getArgs());
        try {

            Object result = pjp.proceed();
            long cost = System.currentTimeMillis() - start;
            log.info("【AOP返回】方法：{}，耗时：{}ms，返回值：{}", methodName, cost, result);
            return result;
        } catch (Throwable t) {
            long cost = System.currentTimeMillis() - start;
            log.error("【AOP异常】方法：{}，耗时：{}ms，异常：{}", methodName, cost, t.getMessage());

            throw t;
        }
    }
}
