package com.hrm.backend.service.impl;

import com.hrm.backend.entity.AccountRole;
import com.hrm.backend.entity.Employee;
import com.hrm.backend.entity.LeaveBalance;
import com.hrm.backend.entity.LeaveRequest;
import com.hrm.backend.entity.LeaveType;
import com.hrm.backend.entity.Role;
import com.hrm.backend.entity.enums.LeaveRequestStatus;
import com.hrm.backend.repository.AccountRoleRepository;
import com.hrm.backend.repository.EmployeeAssignmentRepository;
import com.hrm.backend.repository.EmployeeRepository;
import com.hrm.backend.repository.LeaveBalanceRepository;
import com.hrm.backend.repository.LeaveRequestRepository;
import com.hrm.backend.repository.LeaveRequestStatusHistoryRepository;
import com.hrm.backend.service.LeaveRequestNotificationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LeaveRequestApprovalServiceImplTest {

    @Test
    void approvesSixDaysWhenOnlyFiveAreAvailable() {
        LeaveRequestRepository leaveRequests = mock(LeaveRequestRepository.class);
        LeaveBalanceRepository leaveBalances = mock(LeaveBalanceRepository.class);
        LeaveRequestStatusHistoryRepository statusHistories = mock(LeaveRequestStatusHistoryRepository.class);
        EmployeeRepository employees = mock(EmployeeRepository.class);
        AccountRoleRepository accountRoles = mock(AccountRoleRepository.class);
        LeaveRequestNotificationService notifications = mock(LeaveRequestNotificationService.class);
        LeaveRequestApprovalServiceImpl service = new LeaveRequestApprovalServiceImpl(
                leaveRequests, leaveBalances, statusHistories, employees,
                mock(EmployeeAssignmentRepository.class), accountRoles, notifications);

        Employee employee = Employee.builder().id(10L).build();
        Employee reviewer = Employee.builder().id(20L).build();
        LeaveType leaveType = LeaveType.builder().id(30L).build();
        LeaveRequest request = LeaveRequest.builder()
                .id(40L)
                .employee(employee)
                .leaveType(leaveType)
                .startDate(LocalDate.of(2026, 12, 7))
                .requestedDays(new BigDecimal("6.00"))
                .status(LeaveRequestStatus.PENDING)
                .build();
        LeaveBalance balance = LeaveBalance.builder()
                .allocatedDays(new BigDecimal("5.00"))
                .usedDays(new BigDecimal("0.00"))
                .build();

        when(leaveRequests.findWithEmployeeAndLeaveTypeByIdForUpdate(40L)).thenReturn(Optional.of(request));
        when(employees.findByAccountId(50L)).thenReturn(Optional.of(reviewer));
        when(accountRoles.findByAccountIdWithRole(50L))
                .thenReturn(List.of(AccountRole.builder().role(Role.builder().code("HR").build()).build()));
        when(leaveBalances.findForUpdate(10L, 30L, (short) 2026)).thenReturn(Optional.of(balance));

        var response = service.approve(50L, 40L);

        assertEquals(LeaveRequestStatus.APPROVED, request.getStatus());
        assertEquals(reviewer, request.getReviewedByEmployee());
        assertEquals("APPROVED", response.getStatus());
        assertEquals(new BigDecimal("6.00"), balance.getUsedDays());
        assertEquals(new BigDecimal("-1.00"), response.getRemainingDays());
        verify(statusHistories).save(argThat(history -> history.getOldStatus() == LeaveRequestStatus.PENDING
                && history.getNewStatus() == LeaveRequestStatus.APPROVED));
        verify(notifications).notifyApproved(request);
    }
}
