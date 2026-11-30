package com.example.financialbank.model;

import com.example.financialbank.enums.AvatarColor;
import com.example.financialbank.enums.Role;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;

// Também é o "principal" do Spring Security: uma cópia dele fica serializada na sessão
// (tabela SPRING_SESSION). Por isso o serialVersionUID fixo: sem ele, qualquer campo novo
// mudaria o id calculado pela JVM e todas as sessões abertas deixariam de ser lidas.
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User implements UserDetails {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Column(name = "name", nullable = false)
    private String nome;

    private boolean ativo = true;

    private LocalDateTime atualizadoEm;

    // LGPD: aceite dos Termos de Uso e da Política de Privacidade no cadastro (V12).
    @Column(name = "termos_aceitos_em")
    private LocalDateTime termosAceitosEm;

    @Column(name = "email_user", unique = true, nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    private Role role;

    // Cor do personagem (V14); null mostra as iniciais.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 16)
    private AvatarColor avatar;

    // A API nunca devolve esta entidade (só DTOs), mas fica a trava extra:
    // o hash da senha não sai em JSON nem por getSenha() nem por getPassword().
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false)
    private String senha;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return role.getAuthorities();
    }

    @JsonIgnore
    @Override
    public String getPassword() {
        return this.senha;
    }

    @Override
    public String getUsername() {
        return this.email;
    }

    @Override
    public boolean isAccountNonLocked() {
        return this.ativo;
    }

    @Override
    public boolean isEnabled() {
        return this.ativo;
    }
}
