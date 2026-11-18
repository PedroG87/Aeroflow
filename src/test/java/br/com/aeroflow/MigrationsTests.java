package br.com.aeroflow;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class MigrationsTests {
    private final List<HikariDataSource> bancos = new ArrayList<>();

    private HikariDataSource bancoIsolado() {
        var config = new HikariConfig();
        config.setJdbcUrl("jdbc:h2:mem:migration_" + UUID.randomUUID() + ";MODE=PostgreSQL");
        config.setUsername("sa");
        config.setPassword("");
        config.setMaximumPoolSize(3);
        // Mantem as conexoes fisicas durante a verificacao, como na aplicacao.
        var banco = new HikariDataSource(config);
        bancos.add(banco);
        return banco;
    }

    @AfterEach
    void fecharBancosIsolados() {
        bancos.forEach(HikariDataSource::close);
    }

    private Flyway flyway(HikariDataSource banco, boolean adotarLegado) {
        return Flyway.configure().dataSource(banco).locations("classpath:db/migration")
                .failOnMissingLocations(true).baselineVersion("0").baselineOnMigrate(adotarLegado)
                .cleanDisabled(true).load();
    }

    @Test
    void migrationsCriamTabelasRelacionadasEmBancoVazio() {
        var banco = bancoIsolado();
        var flyway = flyway(banco, false);
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(2);
        var jdbc = new JdbcTemplate(banco);
        for (String tabela : new String[] {"avioes", "voos", "usuarios", "favoritos"}) {
            assertThat(jdbc.queryForObject("select count(*) from " + tabela, Long.class)).isZero();
        }
        assertThat(flyway.info().current().getVersion().toString()).isEqualTo("2");
        assertThat(flyway.getConfiguration().isCleanDisabled()).isTrue();
    }

    @Test
    void reiniciarNaoDuplicaMigrationsNemApagaRegistros() {
        var banco = bancoIsolado();
        var flyway = flyway(banco, false);
        flyway.migrate();
        var jdbc = new JdbcTemplate(banco);
        inserirAeronave(jdbc);
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(jdbc.queryForObject("select modelo from avioes where matricula = 'PR-LEG'", String.class))
                .isEqualTo("Modelo preservado");
    }

    @Test
    void adocaoDeBancoExistenteExigeOptInEPreservaDadosERelacionamentos() {
        var banco = bancoIsolado();
        new ResourceDatabasePopulator(
                new ClassPathResource("db/migration/V1__criar_frota.sql"),
                new ClassPathResource("db/migration/V2__criar_contas_e_favoritos.sql")).execute(banco);
        var jdbc = new JdbcTemplate(banco);
        inserirAeronave(jdbc);
        jdbc.update("insert into usuarios(nome, email, senha_hash, perfil) values (?, ?, ?, ?)",
                "Conta preservada", "legacy@example.test", "hash-preservado-de-teste", "ADMIN");
        jdbc.update("insert into voos(codigo, origem, destino, horario, status, aviao_id) " +
                "select 'AF-LEG', 'Recife', 'Maceió', '10:00', 'Previsto', id from avioes where matricula = 'PR-LEG'");
        jdbc.update("insert into favoritos(usuario_id, aviao_id) select u.id, a.id from usuarios u cross join avioes a");
        assertThatThrownBy(() -> flyway(banco, false).migrate()).isInstanceOf(FlywayException.class);
        assertThat(flyway(banco, true).migrate().migrationsExecuted).isEqualTo(2);
        assertThat(jdbc.queryForObject("select senha_hash from usuarios where email = 'legacy@example.test'", String.class))
                .isEqualTo("hash-preservado-de-teste");
        assertThat(jdbc.queryForObject("select a.matricula from voos v join avioes a on a.id = v.aviao_id", String.class))
                .isEqualTo("PR-LEG");
        assertThat(jdbc.queryForObject("select count(*) from favoritos", Long.class)).isEqualTo(1);
    }

    @Test
    void checksumDetectaAlteracaoDeMigrationJaAplicada() {
        var banco = bancoIsolado();
        var flyway = flyway(banco, false);
        flyway.migrate();
        new JdbcTemplate(banco).update(
                "update \"flyway_schema_history\" set \"checksum\" = \"checksum\" + 1 where \"version\" = '1'");
        assertThat(flyway.validateWithResult().validationSuccessful).isFalse();
    }

    private void inserirAeronave(JdbcTemplate jdbc) {
        jdbc.update("insert into avioes(matricula, modelo, fabricante, capacidade, autonomia, status, proxima_manutencao) " +
                "values (?, ?, ?, ?, ?, ?, ?)", "PR-LEG", "Modelo preservado", "Embraer", 10, 3000, "Disponível", "12/12/2026");
    }
}
