package com.example.restapistarter.example.user.service;

import cn.hutool.core.lang.Assert;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.restapistarter.common.BaseQuery;
import com.example.restapistarter.common.BaseStatusCodeEnum;
import com.example.restapistarter.common.PageWrapper;
import com.example.restapistarter.example.user.dao.UserDao;
import com.example.restapistarter.example.user.model.domain.UserDO;
import com.example.restapistarter.example.user.model.form.CreateUserForm;
import com.example.restapistarter.example.user.model.form.UpdateUserForm;
import com.example.restapistarter.example.user.model.vo.UserVO;
import com.example.restapistarter.exception.BaseException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final int USER_NOT_FOUND_CODE = 1001;
    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    @Transactional
    public UserVO createUser(CreateUserForm form) {
        String username = form.getUsername().trim();
        String displayName = form.getDisplayName().trim();
        assertUsernameAvailable(username, null);

        LocalDateTime now = LocalDateTime.now();
        UserDO user = new UserDO();
        user.setUsername(username);
        user.setDisplayName(displayName);
        user.setGmtCreate(now);
        user.setGmtModify(now);
        user.setDeleted(0);
        userDao.save(user);
        return UserVO.from(user);
    }

    public PageWrapper<UserVO> listUsers(BaseQuery query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        List<UserDO> users = userDao.list(Wrappers.<UserDO>lambdaQuery()
                .orderByDesc(UserDO::getId));
        PageInfo<UserDO> pageInfo = new PageInfo<>(users);
        List<UserVO> userViews = users.stream().map(UserVO::from).collect(Collectors.toList());
        return PageWrapper.of(pageInfo, userViews);
    }

    public UserVO getUser(long id) {
        return UserVO.from(requireUser(id));
    }

    @Transactional
    public UserVO updateUser(long id, UpdateUserForm form) {
        UserDO user = requireUser(id);
        String username = form.getUsername().trim();
        String displayName = form.getDisplayName().trim();
        assertUsernameAvailable(username, id);

        user.setUsername(username);
        user.setDisplayName(displayName);
        user.setGmtModify(LocalDateTime.now());
        userDao.updateById(user);
        return UserVO.from(user);
    }

    @Transactional
    public Boolean deleteUser(long id) {
        requireUser(id);
        userDao.removeById(id);
        return Boolean.TRUE;
    }

    private UserDO requireUser(long id) {
        return Assert.notNull(
                userDao.getById(id),
                () -> new BaseException(USER_NOT_FOUND_CODE, "示例用户不存在"));
    }

    private void assertUsernameAvailable(String username, Long excludeId) {
        Assert.isTrue(
                !userDao.existsUsernameIncludingDeleted(username, excludeId),
                () -> new BaseException(BaseStatusCodeEnum.BUSINESS_ERROR, "用户名已存在"));
    }
}
