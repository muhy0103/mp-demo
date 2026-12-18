package com.itheima.mp.mapper;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.itheima.mp.domain.po.Address;
import com.itheima.mp.domain.po.User;
import com.itheima.mp.service.IUserService;
import com.itheima.mp.service.impl.AddressServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@SpringBootTest
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private IUserService userService;
    @Autowired
    private AddressServiceImpl addressService;

//    @Test
//    void testInsert() {
//        User user = new User();
//     //   user.setId(5L);
//        user.setUsername("rww224");
//        user.setPassword("123");
//        user.setPhone("18688990012");
//        user.setBalance(200);
//        user.setInfo("{\"age\": 26, \"intro\": \"计算机老师\", \"gender\": \"female\"}");
//        user.setCreateTime(LocalDateTime.now());
//        user.setUpdateTime(LocalDateTime.now());
//        userMapper.insert(user);
//    }

    @Test
    void testSelectById() {
        User user = userMapper.selectById(5L);
        System.out.println("user = " + user);
    }
//
//
    @Test
    void testQueryByIds() {
        List<User> users = userMapper.selectByIds(List.of(1L, 2L, 3L, 4L));
        users.forEach(System.out::println);
    }

    @Test
    void testUpdateById() {
        User user = new User();
        user.setId(5L);
        user.setBalance(20000);
        userMapper.updateById(user);
    }

    @Test
    void testDeleteUser() {
        userMapper.deleteById(5L);
    }
    @Test
    void testXmlUser() {
        User user=userMapper.findById(6L);
        System.out.println("user="+user);
    }
    @Test
    void testQueryWrapper(){
        //1.构建查询条件
        QueryWrapper<User> wrapper=new QueryWrapper<User>()
                .select("id","username","info","balance")
                .like("username","o")
                .ge("balance",1000);
        //2.获取数据
        List<User> users = userMapper.selectList(wrapper);
        users.forEach(System.out::println);
    }
    //更新用户名为jack用户的余额为2000
    @Test
    void testUpdateByQueryWrapper(){
        User user=new User();
        user.setBalance(2000);
        QueryWrapper<User> wrapper=new QueryWrapper<User>()
                .eq("username","jack");
        userMapper.update(user,wrapper);
    }
    @Test
    void testUpdateWrapper(){
        List<Long> ids=List.of(1L,2L,4L);
        UpdateWrapper<User> wrapper=new UpdateWrapper<User>()
                .setSql("balance= balance-200")
                .in("id",ids);
        userMapper.update(null,wrapper);
    }
    @Test
    void testLambdaQueryWrapper(){
        QueryWrapper<User> wrapper=new QueryWrapper<User>();
        wrapper.lambda().select(User::getId,User::getUsername,User::getInfo,
                User::getBalance).like(User::getUsername,"o")
                .ge(User::getBalance,1000);
        List<User> users = userMapper.selectList(wrapper);
        users.forEach(System.out::println);
    }
    @Test
    void testCustomWrapper(){
        //1.准备自定义查询条件
        List<Long> ids=List.of(1L,2L,4L);
        QueryWrapper<User> wrapper=new QueryWrapper<User>()
                .in("id",ids);
        //2.调用mapper的自定义方法
        userMapper.deductBalanceByIds(200,wrapper);
    }
    @Test
    void testCustomJoinWrapper(){
        QueryWrapper<User> wrapper=new QueryWrapper<User>()
                .in("u.id",List.of(1L,2L,4L))
                .eq("a.city","北京");
        List<User> users = userMapper.queryUserByWrapper(wrapper);
        users.forEach(System.out::println);
    }
//    @Test
//    void testSaveOneByOne(){
//        long b =System.currentTimeMillis();
//        for(int i=0;i<100000;i++){
//            userService.save(buildUser(i));
//        }
//        long e=System.currentTimeMillis();
//        System.out.println("耗时"+(e-b)+"ms");
//    }
//    private User buildUser(long i){
//        User user=new User();
//        user.setUsername("user_"+i);
//        user.setPassword("123456");
//        user.setPhone(""+(1868899001L)+i);
//        user.setBalance(20000);
//        user.setInfo("{\"age\":24}");
//        user.setCreateTime(LocalDateTime.now());
//        user.setUpdateTime(LocalDateTime.now());
//        return user;
//    }
//    @Test
//    void testSaveBatch(){
//        List<User> list=new ArrayList<>(1000);
//        long b =System.currentTimeMillis();
//        for(int i=0;i<100000;i++){
//            list.add(buildUser(i));
//            if (i%1000==0){
//                userService.saveBatch(list);
//                list.clear();
//            }
//        }
//        long e=System.currentTimeMillis();
//        System.out.println("耗时："+(e-b)+"ms");
//    }
    @Test
    void testDbGet(){
        User user= Db.getById(1L, User.class);
        System.out.println(user);
    }
    //实现复杂条件
    @Test
    void testDbList(){
        List<User> users=Db.lambdaQuery(User.class)
                .like(User::getUsername,"o")
                .ge(User::getBalance,1000).list();
        users.forEach(System.out::println);
    }
    //修改
    @Test
    void testDbUpdate(){
        Db.lambdaUpdate(User.class)
                .set(User::getBalance,2000)
                .eq(User::getUsername,"Jack").update();
    }
    @Test
    void testDeletedByLogic(){
        addressService.removeById(59L);
    }
    @Test
    void testQueryAddress(){
        List<Address> addressList=addressService.list();
        addressList.forEach(System.out::println);
    }
    @Test
    void testService(){
        List<User> list=userService.list();
        list.forEach(System.out::println);
    }
    @Test
    void testPageQuery(){
        //1.分页查询
        Page<User> page=userService.page(new Page<>(1,2));
        //2.总条数
        System.out.println("total="+page.getTotal());
        //3.总页数
        System.out.println("pages="+page.getPages());
        //顺序
        page.addOrder(OrderItem.desc("balance"));
        //4.数据
        List<User> record=page.getRecords();
        record.forEach(System.out::println);
    }
}