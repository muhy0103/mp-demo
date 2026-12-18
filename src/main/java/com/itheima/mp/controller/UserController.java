package com.itheima.mp.controller;

import cn.hutool.core.bean.BeanUtil;
import com.itheima.mp.domain.dto.PageDTO;
import com.itheima.mp.domain.dto.UserFormDTO;
import com.itheima.mp.domain.po.User;
import com.itheima.mp.domain.query.UserQuery;
import com.itheima.mp.domain.vo.UserVO;
import com.itheima.mp.service.IUserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Api(tags = "用户管理接口")
@RestController
@RequestMapping("users")
@RequiredArgsConstructor
public class UserController {
    private final IUserService userService;
    @PostMapping
    @ApiOperation("新增用户")
    public void saveUser(@RequestBody UserFormDTO userFormDTO) {
        User user= BeanUtil.copyProperties(userFormDTO, User.class);
        userService.save(user);
    }
    @DeleteMapping("/{id}")
    @ApiOperation("删除用户")
    public void removeUserById(@PathVariable("id") Long userId) {
        userService.removeById(userId);
    }
    @GetMapping("/{id}")
    @ApiOperation("根据id查询用户")
    public UserVO queryUserById(@PathVariable("id") Long userId) {
//        User user = userService.getById(userId);
//        return BeanUtil.copyProperties(user, UserVO.class);
        return userService.queryUserAndAddressById(userId);
    }
    @GetMapping
    @ApiOperation("根据id集合查询用户")
    public List<UserVO> queryUserByIds(@RequestParam("ids") List<Long> ids) {
        List<User> users = userService.listByIds(ids);
        return BeanUtil.copyToList(users,UserVO.class);
    }
    @PutMapping("{id}/deduction/{money}")
    @ApiOperation("扣减用户余额")
    public void deductBalance(@PathVariable("id")Long id,@PathVariable("money") Integer money){
        userService.deductBalance(id,money);
    }
    //实现一个根据复杂条件查询用户的接口，查询条件：name：可以为空，status，minBalance，maxbalance之内
    @GetMapping("/list")
    @ApiOperation("根据复杂条件查询用户")
    public List<UserVO> queryUser(UserQuery userQuery){
//        String username=userQuery.getName();
//        Integer status=userQuery.getStatus();
//        Integer minBalance=userQuery.getMinBalance();
//        Integer maxBalance=userQuery.getMaxBalance();
//        LambdaQueryWrapper<User> wrapper=new QueryWrapper<User>().lambda()
//                .like(username!=null,User::getUsername,username)
//                .eq(status!=null,User::getStatus,status)
//                .ge(minBalance!=null,User::getBalance,minBalance)
//                .le(maxBalance!=null,User::getBalance,maxBalance);
//        //查询用户
//        List<User> list=userService.list(wrapper);
//        List<User> users=userService.lambdaQuery()
//                .like(username!=null,User::getUsername,username)
//                .eq(status!=null,User::getStatus,status)
//                .ge(minBalance!=null,User::getBalance,minBalance)
//                .le(maxBalance!=null,User::getBalance,maxBalance).list();
        List<User> users=userService.queryUsers(userQuery);
        return BeanUtil.copyToList(users,UserVO.class);
    }
    @GetMapping("/page")
    public PageDTO<UserVO> queryUserPage(UserQuery userQuery){
        return userService.queryUsersPage(userQuery);
    }
}
