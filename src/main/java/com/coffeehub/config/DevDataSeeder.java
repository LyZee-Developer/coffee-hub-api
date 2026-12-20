package com.coffeehub.config;

import com.coffeehub.constant.RoleConstant;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.model.Branch;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.RoleRepository;
import com.coffeehub.repository.UserAccountRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dev only: two demo branches, an OWNER employee and its login. The sign-in comes from env vars
 * COFFEEHUB_DEV_OWNER_USERNAME / COFFEEHUB_DEV_OWNER_PASSWORD. Idempotent; never logs the values.
 * The company row and the roles already exist: the Flyway migration creates them.
 */
@Component
@Profile("dev")
@Slf4j
public class DevDataSeeder implements ApplicationRunner {

    private static final String OWNER_EMPLOYEE_CODE = "EMP001";

    private final BranchRepository branchRepository;
    private final RoleRepository roleRepository;
    private final EmployeeRepository employeeRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String ownerUsername;
    private final String ownerPassword;

    public DevDataSeeder(BranchRepository branchRepository, RoleRepository roleRepository,
            EmployeeRepository employeeRepository, UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder, Clock clock,
            @Value("${COFFEEHUB_DEV_OWNER_USERNAME:}") String ownerUsername,
            @Value("${COFFEEHUB_DEV_OWNER_PASSWORD:}") String ownerPassword) {
        this.branchRepository = branchRepository;
        this.roleRepository = roleRepository;
        this.employeeRepository = employeeRepository;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.ownerUsername = ownerUsername == null ? "" : ownerUsername.strip();
        this.ownerPassword = ownerPassword == null ? "" : ownerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (ownerUsername.isEmpty() || ownerPassword.isEmpty()) {
            log.warn("Dev seed skipped: set COFFEEHUB_DEV_OWNER_USERNAME and COFFEEHUB_DEV_OWNER_PASSWORD to create the demo owner.");
            return;
        }
        if (userAccountRepository.existsByUsernameIgnoringCase(ownerUsername)) {
            log.info("Dev seed skipped: the demo owner already exists.");
            return;
        }
        if (employeeRepository.existsByEmployeeCodeIgnoringCase(OWNER_EMPLOYEE_CODE)) {
            log.warn("Dev seed skipped: employee {} exists but has a different username.", OWNER_EMPLOYEE_CODE);
            return;
        }
        Role ownerRole = roleRepository.findByCodeIgnoringCase(RoleConstant.OWNER)
                .orElseThrow(() -> new IllegalStateException("Role OWNER is missing: did the Flyway migration run?"));

        createBranchIfMissing("DT-01", "ផ្សារថ្មី", "Downtown");
        createBranchIfMissing("RS-01", "មាត់ទន្លេ", "Riverside");

        Employee owner = new Employee(ownerRole, OWNER_EMPLOYEE_CODE, "ម្ចាស់ហាងសាកល្បង", Gender.OTHER);
        owner.setFullNameEn("Demo Owner");
        employeeRepository.save(owner);

        Instant now = Instant.now(clock);
        userAccountRepository.save(new UserAccount(owner, ownerUsername, passwordEncoder.encode(ownerPassword), now));
        log.info("Dev seed created the demo branches, an owner employee and its login.");
    }

    private void createBranchIfMissing(String code, String name, String nameEn) {
        if (branchRepository.findByCodeIgnoringCase(code).isPresent()) {
            return;
        }
        Branch branch = new Branch(code, name);
        branch.setNameEn(nameEn);
        branchRepository.save(branch);
    }
}
