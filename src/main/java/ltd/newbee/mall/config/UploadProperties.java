package ltd.newbee.mall.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * 上传目录配置：本地 Windows 与 K8s 容器路径不同，由配置文件 file.upload.dic 决定，
 * 默认值为 Windows 本地路径，容器部署时在 application-k8s.properties 中覆盖。
 */
@Component
@ConfigurationProperties(prefix = "file.upload")
public class UploadProperties {

    /** 上传文件的默认url前缀，根据部署设置自行修改 */
    private String dic = "D:\\upload\\";

    public String getDic() {
        // 资源映射 "file:" + dic 要求以分隔符结尾，否则拼出的路径少一层目录
        if (!dic.endsWith("/") && !dic.endsWith("\\")) {
            return dic + File.separator;
        }
        return dic;
    }

    public void setDic(String dic) {
        this.dic = dic;
    }
}
