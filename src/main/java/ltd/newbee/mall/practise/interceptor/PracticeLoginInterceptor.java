package ltd.newbee.mall.practise.interceptor;

import ltd.newbee.mall.common.Constants;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class PracticeLoginInterceptor implements HandlerInterceptor {


    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
      
        if (request.getSession().getAttribute(Constants.MALL_USER_SESSION_KEY) == null) {
            // 没登录：跳到登录页，拦下
            response.sendRedirect(request.getContextPath() + "/practice/login");
            return false;
        }
        // 已登录：放行
        return true;
    }


    @Override
    public void postHandle(HttpServletRequest request,
                           HttpServletResponse response,
                           Object handler,
                           ModelAndView modelAndView) throws Exception {
    }


    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) throws Exception {
    }
}
