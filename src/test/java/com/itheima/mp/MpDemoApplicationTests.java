//package com.itheima.mp;
//
//import com.itheima.mp.domain.po.User;
//import com.itheima.mp.mapper.UserMapper;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import java.time.LocalDateTime;
//
//@SpringBootTest
//class MpDemoApplicationTests {
//
//    @Autowired
//    private UserMapper userMapper;
//
//    @Test
//    void contextLoads() {
//
//    }
//    @Test
//    void testInsert(){
//        User user = new User();
//        user.setId(5L);
//        user.setUsername("lisi");
//        user.setPassword("123456");
//        user.setPhone("1888888888");
//        user.setBalance(200);
//        user.setInfo("{\"name\":\"lisi\",\"age\":20}");
//        user.setCreateTime(LocalDateTime.now());
//        user.setUpdateTime(LocalDateTime.now());
//        userMapper.insert(user);
//    }
//}
