package ltd.newbee.mall.practise.controller;

import cn.hutool.captcha.ShearCaptcha;
import ltd.newbee.mall.common.Constants;
import ltd.newbee.mall.common.ServiceResultEnum;
import ltd.newbee.mall.practise.service.PracticeUserService;
import ltd.newbee.mall.util.MD5Util;
import ltd.newbee.mall.util.Result;
import ltd.newbee.mall.util.ResultGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;


@Controller
public class PersonalPractiseController {

    @Autowired
    private PracticeUserService practiceUserService;

    // 登录页：GET /practice/login（先复用现成页面 mall/login）
    @GetMapping("/practice/login")
    public String loginPage() {
        return "mall/login";   // 这行先给你，省得卡在页面
    }

    // 处理登录：POST /practice/login
    @PostMapping("/practice/login")
    @ResponseBody
    public Result login(@RequestParam("loginName") String loginName ,@RequestParam("verifyCode") String verifyCode,@RequestParam("password") String password, HttpSession httpSession ) {
        // TODO 1：三个字段非空校验（用 ResultGenerator.genFailResult）

        if(!StringUtils.hasText(loginName) ){
            return ResultGenerator.genFailResult(ServiceResultEnum.LOGIN_NAME_NULL.getResult());
        }
        if (!StringUtils.hasText(password)) {
            return ResultGenerator.genFailResult(ServiceResultEnum.LOGIN_PASSWORD_NULL.getResult());
        }
        if (!StringUtils.hasText(verifyCode)) {
            return ResultGenerator.genFailResult(ServiceResultEnum.LOGIN_VERIFY_CODE_NULL.getResult());
        }
        ShearCaptcha shearCaptcha = (ShearCaptcha) httpSession.getAttribute(Constants.MALL_VERIFY_CODE_KEY);
        if (shearCaptcha == null || !shearCaptcha.verify(verifyCode)) {
            return ResultGenerator.genFailResult(ServiceResultEnum.LOGIN_VERIFY_CODE_ERROR.getResult());
        }
        String loginResult = practiceUserService.login(loginName, MD5Util.MD5Encode(password, "UTF-8"), httpSession);

        if (ServiceResultEnum.SUCCESS.getResult().equals(loginResult)) {

            httpSession.removeAttribute(Constants.MALL_VERIFY_CODE_KEY);
            return ResultGenerator.genSuccessResult();
        }

        return ResultGenerator.genFailResult(loginResult);

    }
}