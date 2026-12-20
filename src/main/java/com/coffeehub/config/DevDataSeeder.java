package com.coffeehub.config;

import com.coffeehub.enumeration.EmployeeRole;
import com.coffeehub.model.Business;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Branch;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BusinessRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.BranchRepository;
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
 * Dev only: one fake business, two branches and an OWNER whose sign-in comes from env vars
 * COFFEEHUB_DEV_OWNER_EMAIL / COFFEEHUB_DEV_OWNER_PASSWORD. Idempotent; never logs the values.
 */
@Component
@Profile("dev")
@Slf4j
public class DevDataSeeder implements ApplicationRunner {

    private final BusinessRepository businessRepository;
    private final BranchRepository branchRepository;
    private final EmployeeRepository employeeRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String ownerEmail;
    private final String ownerPassword;

    public DevDataSeeder(BusinessRepository businessRepository, BranchRepository branchRepository,
            EmployeeRepository employeeRepository, UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder, Clock clock,
            @Value("${COFFEEHUB_DEV_OWNER_EMAIL:}") String ownerEmail,
            @Value("${COFFEEHUB_DEV_OWNER_PASSWORD:}") String ownerPassword) {
        this.businessRepository = businessRepository;
        this.branchRepository = branchRepository;
        this.employeeRepository = employeeRepository;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.ownerEmail = ownerEmail == null ? "" : ownerEmail.strip();
        this.ownerPassword = ownerPassword == null ? "" : ownerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (ownerEmail.isEmpty() || ownerPassword.isEmpty()) {
            log.warn("Dev seed skipped: set COFFEEHUB_DEV_OWNER_EMAIL and COFFEEHUB_DEV_OWNER_PASSWORD to create the demo owner.");
            return;
        }
        if (employeeRepository.existsByEmailIgnoringCase(ownerEmail)) {
            log.info("Dev seed skipped: the demo owner already exists.");
            return;
        }
        Instant now = Instant.now(clock);
        Business business = businessRepository.save(new Business("Demo Coffee Co."));
        branchRepository.save(new Branch(business, "DT-01", "Demo Branch - Downtown", true));
        branchRepository.save(new Branch(business, "RS-01", "Demo Branch - Riverside", true));
        Employee owner = employeeRepository.save(
                new Employee(business, "Demo Owner", ownerEmail, null, EmployeeRole.OWNER, true));
        userAccountRepository.save(new UserAccount(owner, passwordEncoder.encode(ownerPassword), true, now));
        log.info("Dev seed created the demo business, two branches and an owner account.");
    }
}
