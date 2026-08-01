package com.example.restapistarter.auth.dao.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.restapistarter.auth.dao.AuthTokenDao;
import com.example.restapistarter.auth.mapper.AuthTokenMapper;
import com.example.restapistarter.auth.model.domain.AuthTokenDO;
import org.springframework.stereotype.Repository;

@Repository
public class AuthTokenDaoImpl extends ServiceImpl<AuthTokenMapper, AuthTokenDO> implements AuthTokenDao {
}
