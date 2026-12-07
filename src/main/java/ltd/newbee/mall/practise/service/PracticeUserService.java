package ltd.newbee.mall.practise.service;

import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;

@Service
public interface PracticeUserService {
    String login(String loginName, String passwordMD5, HttpSession session);
}
