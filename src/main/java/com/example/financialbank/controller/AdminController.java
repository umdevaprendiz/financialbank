package com.example.financialbank.controller;

import com.example.financialbank.dto.request.UserUpdateDTO;
import com.example.financialbank.dto.response.AdminUserView;
import com.example.financialbank.model.User;
import com.example.financialbank.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Gerencia contas (dados de cadastro e acesso). Não expõe as finanças de ninguém.
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/users")
    public List<AdminUserView> listarUsuarios() {
        return service.listarUsuarios().stream().map(AdminUserView::of).toList();
    }

    @GetMapping("/users/{id}")
    public AdminUserView buscarPorId(@PathVariable Long id) {
        return AdminUserView.of(service.buscarPorId(id));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deletarUsuario(@PathVariable Long id, @AuthenticationPrincipal User admin) {
        service.deletarUsuario(id, admin);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/users/{id}")
    public AdminUserView editarUsuario(@PathVariable Long id, @Valid @RequestBody UserUpdateDTO dto) {
        return AdminUserView.of(service.editarUsuario(id, dto));
    }

    @PatchMapping("/users/{id}/bloquear")
    public AdminUserView bloquearUsuario(@PathVariable Long id, @AuthenticationPrincipal User admin) {
        return AdminUserView.of(service.bloquearUsuario(id, admin));
    }

    @PatchMapping("/users/{id}/desbloquear")
    public AdminUserView desbloquearUsuario(@PathVariable Long id) {
        return AdminUserView.of(service.desbloquearUsuario(id));
    }
}
