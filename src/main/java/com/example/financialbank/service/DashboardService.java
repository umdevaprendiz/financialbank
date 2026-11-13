package com.example.financialbank.service;

import com.example.financialbank.dto.DashboardDTO;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final TransactionService transactionService;
    private final AccountService accountService;

    public DashboardService(TransactionService transactionService, AccountService accountService) {
        this.transactionService = transactionService;
        this.accountService = accountService;
    }

    //onde criamos o metódo para montar o dashboard. passando
    public DashboardDTO montarDashboard(){
        DashboardDTO dashBoardDTO = new DashboardDTO();
        dashBoardDTO.setTransactionToday(transactionService.countToday());
        dashBoardDTO.setVolumeFinanceToday(transactionService.sumAmountToday());
        dashBoardDTO.setTransactionTypeSummary(transactionService.countGroupByType());
        dashBoardDTO.setAccountActive(accountService.countActive());
        dashBoardDTO.setAccountBlocked(accountService.countBlocked());
        return dashBoardDTO;
    }

}
