package fr.bsf.passeport.infrastructure.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
class DemoDataIT {

    @Container
    private static final GenericContainer<?> POSTGRES = new GenericContainer<>("postgres:18-alpine")
            .withEnv("POSTGRES_DB", "passeport")
            .withEnv("POSTGRES_USER", "passeport")
            .withEnv("POSTGRES_PASSWORD", "passeport")
            .withExposedPorts(5432)
            .waitingFor(Wait.forLogMessage(".*database system is ready to accept connections.*", 2));

    private static String url;

    @BeforeAll
    static void migrate() {
        url = "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5432) + "/passeport";
        Flyway.configure()
                .dataSource(url, "passeport", "passeport")
                .locations("classpath:db/migration", "classpath:db/dev")
                .load()
                .migrate();
    }

    @Test
    void demoData_isLoaded_andCanBeLoadedAgainWithoutError() throws Exception {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(Files.readString(Path.of("src/main/resources/db/dev/R__demo_data.sql")));

            assertThat(count(statement, "SELECT count(*) FROM goal")).isEqualTo(16);
            assertThat(count(statement, "SELECT count(*) FROM proof")).isEqualTo(4);
            assertThat(count(statement, "SELECT count(*) FROM proof_skill")).isEqualTo(5);
            assertThat(count(statement, "SELECT count(*) FROM history")).isEqualTo(14);
        }
    }

    @Test
    void everyGoalStatus_followsTheDecisionsOnItsProofs() throws SQLException {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            long inconsistent = count(statement, """
                    SELECT count(*) FROM goal g
                    WHERE g.status <> CASE
                        WHEN EXISTS (SELECT 1 FROM proof_skill ps JOIN proof p ON p.id = ps.proof_id
                                     WHERE p.apprentice_id = g.apprentice_id AND p.project_id = g.project_id
                                       AND ps.skill_code = g.skill_code AND ps.status = 'VALIDATED') THEN 'ACQUIRED'
                        WHEN EXISTS (SELECT 1 FROM proof_skill ps JOIN proof p ON p.id = ps.proof_id
                                     WHERE p.apprentice_id = g.apprentice_id AND p.project_id = g.project_id
                                       AND ps.skill_code = g.skill_code
                                       AND ps.status IN ('PENDING', 'CHANGES_REQUESTED')) THEN 'IN_PROGRESS'
                        ELSE 'TARGETED' END
                    """);
            long linesWithoutGoal = count(statement, """
                    SELECT count(*) FROM proof_skill ps JOIN proof p ON p.id = ps.proof_id
                    WHERE NOT EXISTS (SELECT 1 FROM goal g WHERE g.apprentice_id = p.apprentice_id
                                      AND g.project_id = p.project_id AND g.skill_code = ps.skill_code)
                    """);

            assertThat(inconsistent).isZero();
            assertThat(linesWithoutGoal).isZero();
        }
    }

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(url, "passeport", "passeport");
    }

    private static long count(Statement statement, String sql) throws SQLException {
        try (ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }
}
