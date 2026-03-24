package com.xianmu.family.service;

import com.xianmu.common.exception.BusinessException;
import com.xianmu.family.entity.Family;
import com.xianmu.family.entity.FamilyMember;
import com.xianmu.family.feign.TradeFeignClient;
import com.xianmu.family.mapper.FamilyApprovalMapper;
import com.xianmu.family.mapper.FamilyContributionMapper;
import com.xianmu.family.mapper.FamilyMapper;
import com.xianmu.family.mapper.FamilyMemberMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FamilyServiceTest {

    @Mock
    private FamilyMapper familyMapper;

    @Mock
    private FamilyMemberMapper memberMapper;

    @Mock
    private FamilyApprovalMapper approvalMapper;

    @Mock
    private FamilyContributionMapper contributionMapper;

    @Mock
    private TradeFeignClient tradeFeignClient;

    @InjectMocks
    private FamilyService familyService;

    @Test
    void shouldRejectReadingMembersWhenUserIsNotFamilyMember() {
        Family family = new Family();
        family.setId(10L);

        when(familyMapper.selectById(10L)).thenReturn(family);
        when(memberMapper.selectOne(org.mockito.ArgumentMatchers.any())).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> familyService.getMembers(10L, 1L)
        );

        assertEquals("User is not a family member", exception.getMessage());
        verify(memberMapper, never()).selectList(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldRejectRoleChangeWhenOperatorIsNotAdmin() {
        Family family = new Family();
        family.setId(10L);

        FamilyMember operator = new FamilyMember();
        operator.setFamilyId(10L);
        operator.setUserId(1L);
        operator.setRole(2);

        when(familyMapper.selectById(10L)).thenReturn(family);
        when(memberMapper.selectOne(org.mockito.ArgumentMatchers.any())).thenReturn(operator);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> familyService.setMemberRole(10L, 1L, 2L, 1)
        );

        assertEquals("Administrator permission required", exception.getMessage());
    }

    @Test
    void shouldReturnMembersForFamilyMember() {
        Family family = new Family();
        family.setId(10L);

        FamilyMember member = new FamilyMember();
        member.setFamilyId(10L);
        member.setUserId(1L);
        member.setRole(2);

        when(familyMapper.selectById(10L)).thenReturn(family);
        when(memberMapper.selectOne(org.mockito.ArgumentMatchers.any())).thenReturn(member);
        when(memberMapper.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(member));

        List<FamilyMember> result = familyService.getMembers(10L, 1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getUserId());
    }
}
