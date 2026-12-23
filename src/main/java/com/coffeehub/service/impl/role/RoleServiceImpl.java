package com.coffeehub.service.impl.role;

import com.coffeehub.dto.RoleSummary;
import com.coffeehub.repository.RoleRepository;
import com.coffeehub.service.RoleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;

    @Override
    public List<RoleSummary> findOptions() {
        return roleRepository.findByActiveTrueOrderByCodeAsc().stream().map(RoleSummary::from).toList();
    }
}
