package com.coffeehub.config;

import com.coffeehub.constant.RoleConstant;
import com.coffeehub.enumeration.Gender;
import com.coffeehub.model.Branch;
import com.coffeehub.model.BusinessSettings;
import com.coffeehub.model.Employee;
import com.coffeehub.model.Role;
import com.coffeehub.model.UserAccount;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.BusinessSettingsRepository;
import com.coffeehub.repository.EmployeeRepository;
import com.coffeehub.repository.RoleRepository;
import com.coffeehub.repository.UserAccountRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dev only: the company settings row, the roles OWNER / MANAGER / CASHIER, two demo branches, an OWNER employee and its login. The sign-in comes from env vars
 * COFFEEHUB_DEV_OWNER_USERNAME / COFFEEHUB_DEV_OWNER_PASSWORD. Idempotent; never logs the values.
 * The migration creates no rows (in a real installation the owner fills them in from the UI), so dev creates demo ones here.
 */
@Component
@Profile("dev")
@Slf4j
public class DevDataSeeder implements ApplicationRunner {

    private final BusinessSettingsRepository businessSettingsRepository;
    private final BranchRepository branchRepository;
    private final RoleRepository roleRepository;
    private final EmployeeRepository employeeRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String ownerUsername;
    private final String ownerPassword;

    public DevDataSeeder(BusinessSettingsRepository businessSettingsRepository, BranchRepository branchRepository,
            RoleRepository roleRepository,
            EmployeeRepository employeeRepository, UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder, Clock clock,
            @Value("${COFFEEHUB_DEV_OWNER_USERNAME:}") String ownerUsername,
            @Value("${COFFEEHUB_DEV_OWNER_PASSWORD:}") String ownerPassword) {
        this.businessSettingsRepository = businessSettingsRepository;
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
        createBusinessSettingsIfMissing();
        Role ownerRole = createRoleIfMissing(RoleConstant.OWNER, "ម្ចាស់ហាង", "Owner");
        createRoleIfMissing(RoleConstant.MANAGER, "អ្នកគ្រប់គ្រង", "Manager");
        createRoleIfMissing(RoleConstant.CASHIER, "អ្នកគិតលុយ", "Cashier");

        createBranchIfMissing("DT-01", "ផ្សារថ្មី", "Downtown");
        createBranchIfMissing("RS-01", "មាត់ទន្លេ", "Riverside");

        Employee owner = new Employee(ownerRole, "ម្ចាស់ហាងសាកល្បង", Gender.OTHER);
        owner.setFullNameEn("Demo Owner");
        employeeRepository.save(owner);

        LocalDateTime now = LocalDateTime.now(clock);
        userAccountRepository.save(new UserAccount(owner, ownerUsername, passwordEncoder.encode(ownerPassword), now));
        log.info("Dev seed created the demo settings, roles, branches, an owner employee and its login.");
    }

    private void createBusinessSettingsIfMissing() {
        if (businessSettingsRepository.existsById(BusinessSettings.SINGLE_ROW_ID)) {
            return;
        }
        BusinessSettings settings = new BusinessSettings("ហាងកាហ្វេសាកល្បង");
        settings.setNameEn("Demo Coffee");
        businessSettingsRepository.save(settings);
    }

    private Role createRoleIfMissing(String code, String name, String nameEn) {
        return roleRepository.findByCodeIgnoringCase(code).orElseGet(() -> {
            Role role = new Role(code, name);
            role.setNameEn(nameEn);
            return roleRepository.save(role);
        });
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
