package com.example.financialbank.repository;

import com.example.financialbank.dto.response.DailyTotalView;
import com.example.financialbank.dto.response.SpendingByCategoryView;
import com.example.financialbank.dto.response.SpendingByMethodView;
import com.example.financialbank.model.ExpenseEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Tudo filtra pelo id do usuário da sessão: ninguém lê gasto de outra pessoa.
// Períodos são sempre [início, fim): o fim fica de fora, então um gasto às 23:59:59.9
// do último dia entra no mês certo e nenhum gasto conta em dois meses.
public interface ExpenseEntryRepository extends JpaRepository<ExpenseEntry, Long>, JpaSpecificationExecutor<ExpenseEntry> {

    // Histórico filtrado e paginado (ExpenseSpecifications). A categoria vem no mesmo SELECT.
    @Override
    @EntityGraph(attributePaths = "category")
    Page<ExpenseEntry> findAll(Specification<ExpenseEntry> spec, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Optional<ExpenseEntry> findByIdAndUserId(Long id, Long userId);

    // Todos os gastos da pessoa, do mais antigo ao mais novo (cópia dos dados, LGPD).
    @EntityGraph(attributePaths = "category")
    List<ExpenseEntry> findByUserIdOrderByDateCreationAscIdAsc(Long userId);

    @Query("""
        select coalesce(sum(e.amount), 0)
        from ExpenseEntry e
        where e.user.id = :userId and e.dateCreation >= :start and e.dateCreation < :end
        """)
    BigDecimal sumAmount(@Param("userId") Long userId,
                         @Param("start") LocalDateTime start,
                         @Param("end") LocalDateTime end);

    @Query("""
        select count(e)
        from ExpenseEntry e
        where e.user.id = :userId and e.dateCreation >= :start and e.dateCreation < :end
        """)
    long countInPeriod(@Param("userId") Long userId,
                       @Param("start") LocalDateTime start,
                       @Param("end") LocalDateTime end);

    @Query("""
        select coalesce(sum(e.amount), 0)
        from ExpenseEntry e
        where e.user.id = :userId and e.worthIt = false and e.dateCreation >= :start and e.dateCreation < :end
        """)
    BigDecimal sumNotWorthIt(@Param("userId") Long userId,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end);

    @Query("""
        select count(e)
        from ExpenseEntry e
        where e.user.id = :userId and e.worthIt = false and e.dateCreation >= :start and e.dateCreation < :end
        """)
    long countNotWorthIt(@Param("userId") Long userId,
                         @Param("start") LocalDateTime start,
                         @Param("end") LocalDateTime end);

    // Soma e contagem feitas no banco, sem trazer cada gasto do mês para a memória.
    @Query("""
        select new com.example.financialbank.dto.response.SpendingByMethodView(e.paymentMethod, sum(e.amount), count(e))
        from ExpenseEntry e
        where e.user.id = :userId and e.dateCreation >= :start and e.dateCreation < :end
        group by e.paymentMethod
        order by sum(e.amount) desc
        """)
    List<SpendingByMethodView> sumByPaymentMethod(@Param("userId") Long userId,
                                                  @Param("start") LocalDateTime start,
                                                  @Param("end") LocalDateTime end);

    // LEFT JOIN: os gastos sem categoria aparecem como um grupo com id nulo.
    @Query("""
        select new com.example.financialbank.dto.response.SpendingByCategoryView(
            c.id, c.name, c.color, c.icon, sum(e.amount), count(e))
        from ExpenseEntry e left join e.category c
        where e.user.id = :userId and e.dateCreation >= :start and e.dateCreation < :end
        group by c.id, c.name, c.color, c.icon
        order by sum(e.amount) desc
        """)
    List<SpendingByCategoryView> sumByCategory(@Param("userId") Long userId,
                                               @Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);

    // Só os dias com gasto; o service completa os dias vazios com zero.
    @Query("""
        select new com.example.financialbank.dto.response.DailyTotalView(cast(e.dateCreation as LocalDate), sum(e.amount))
        from ExpenseEntry e
        where e.user.id = :userId and e.dateCreation >= :start and e.dateCreation < :end
        group by cast(e.dateCreation as LocalDate)
        order by cast(e.dateCreation as LocalDate)
        """)
    List<DailyTotalView> sumByDay(@Param("userId") Long userId,
                                  @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);

    // Maiores gastos do período, com a categoria no mesmo SELECT.
    @EntityGraph(attributePaths = "category")
    @Query("""
        select e from ExpenseEntry e
        where e.user.id = :userId and e.dateCreation >= :start and e.dateCreation < :end
        order by e.amount desc, e.dateCreation desc, e.id desc
        """)
    List<ExpenseEntry> findTopInPeriod(@Param("userId") Long userId,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end,
                                       Pageable limit);


    // Gastos marcados como "não valeu a pena", por categoria (InsightService).
    @Query("""
        select new com.example.financialbank.dto.response.SpendingByCategoryView(
            c.id, c.name, c.color, c.icon, sum(e.amount), count(e))
        from ExpenseEntry e left join e.category c
        where e.user.id = :userId and e.worthIt = false and e.dateCreation >= :start and e.dateCreation < :end
        group by c.id, c.name, c.color, c.icon
        order by sum(e.amount) desc
        """)
    List<SpendingByCategoryView> sumNotWorthItByCategory(@Param("userId") Long userId,
                                                         @Param("start") LocalDateTime start,
                                                         @Param("end") LocalDateTime end);

    // [descrição, valor] dos gastos com descrição no período (termos que mais cresceram).
    @Query("""
        select e.description, e.amount
        from ExpenseEntry e
        where e.user.id = :userId and e.description is not null and e.dateCreation >= :start and e.dateCreation < :end
        """)
    List<Object[]> descriptionsInPeriod(@Param("userId") Long userId,
                                        @Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end);

    // ---- Sugestão de categoria (CategoryService.suggest) ----

    @Query("""
        select e.category.id
        from ExpenseEntry e
        where e.user.id = :userId and e.category is not null and e.description = :description
        group by e.category.id
        order by count(e) desc, max(e.dateCreation) desc
        """)
    List<Long> mostUsedCategoryForDescription(@Param("userId") Long userId,
                                              @Param("description") String description,
                                              Pageable limit);

    @Query("""
        select e.category.id
        from ExpenseEntry e
        where e.user.id = :userId and e.category is not null and e.description like :prefix escape '\\'
        group by e.category.id
        order by count(e) desc, max(e.dateCreation) desc
        """)
    List<Long> mostUsedCategoryForPrefix(@Param("userId") Long userId,
                                         @Param("prefix") String prefix,
                                         Pageable limit);
}
