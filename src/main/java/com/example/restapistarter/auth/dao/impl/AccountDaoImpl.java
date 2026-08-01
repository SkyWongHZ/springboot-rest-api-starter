package com.example.restapistarter.auth.dao.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.restapistarter.auth.dao.AccountDao;
import com.example.restapistarter.auth.mapper.AccountMapper;
import com.example.restapistarter.auth.model.domain.AccountDO;
import org.springframework.stereotype.Repository;

@Repository
public class AccountDaoImpl extends ServiceImpl<AccountMapper, AccountDO> implements AccountDao {
}
