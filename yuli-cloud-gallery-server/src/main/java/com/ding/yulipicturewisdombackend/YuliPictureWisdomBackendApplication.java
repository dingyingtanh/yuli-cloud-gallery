package com.ding.yulipicturewisdombackend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
// 指定Mapper接口的包扫描路径
@MapperScan("com.ding.yulipicturewisdombackend.mapper")
// 启用AspectJ自动代理
@EnableAspectJAutoProxy(exposeProxy = true)
public class YuliPictureWisdomBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(YuliPictureWisdomBackendApplication.class, args);
    }

}
