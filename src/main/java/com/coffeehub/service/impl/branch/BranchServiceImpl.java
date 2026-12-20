package com.coffeehub.service.impl.branch;

import com.coffeehub.constant.BranchConstant;
import com.coffeehub.constant.ErrorCode;
import com.coffeehub.dto.BranchResponse;
import com.coffeehub.dto.PageResponse;
import com.coffeehub.exception.ConflictException;
import com.coffeehub.exception.ResourceNotFoundException;
import com.coffeehub.exception.ValidationFailedException;
import com.coffeehub.model.Branch;
import com.coffeehub.repository.BranchRepository;
import com.coffeehub.repository.EmployeeBranchRepository;
import com.coffeehub.repository.EmployeeBranchRepository.BranchEmployeeCount;
import com.coffeehub.service.BranchService;
import com.coffeehub.specification.BranchSpecification;
import com.coffeehub.specification.filter.BranchRequestFilter;
import com.coffeehub.vo.branch.BranchRequest;
import com.coffeehub.vo.common.StatusRequest;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchServiceImpl implements BranchService {

    private static final String ID = "id";

    private final BranchRepository branchRepository;
    private final EmployeeBranchRepository employeeBranchRepository;

    @Override
    public PageResponse<BranchResponse> findAll(BranchRequestFilter filter, Pageable pageable) {
        checkSortFields(pageable.getSort());
        Page<Branch> branches = branchRepository.findAll(BranchSpecification.of(filter), withIdTieBreak(pageable));
        Map<Long, Long> employeeCounts = countActiveEmployees(branches.getContent());
        return PageResponse.from(branches,
                branch -> BranchResponse.from(branch, employeeCounts.getOrDefault(branch.getId(), 0L)));
    }

    @Override
    public BranchResponse findById(Long id) {
        return toResponse(getOneOrThrow(id));
    }

    @Override
    @Transactional
    public BranchResponse create(BranchRequest request) {
        checkCodeAndNameAreFree(request, null);
        Branch branch = new Branch(request.getCode(), request.getName());
        mapData(branch, request);
        Branch saved = branchRepository.saveAndFlush(branch);
        return BranchResponse.from(saved, 0);
    }

    @Override
    @Transactional
    public BranchResponse update(Long id, BranchRequest request) {
        Branch branch = getOneOrThrow(id);
        checkCodeAndNameAreFree(request, id);
        mapData(branch, request);
        Branch saved = branchRepository.saveAndFlush(branch);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public BranchResponse changeStatus(Long id, StatusRequest request) {
        Branch branch = getOneOrThrow(id);
        boolean deactivating = branch.isActive() && !request.getActive();
        if (deactivating && branchRepository.countByActiveTrue() == 1) {
            // contract 2.5: the café must always keep at least one active branch
            throw new ConflictException(ErrorCode.LAST_ACTIVE_BRANCH, "active", BranchConstant.LAST_ACTIVE_BRANCH);
        }
        branch.setActive(request.getActive());
        Branch saved = branchRepository.saveAndFlush(branch);
        return toResponse(saved);
    }

    private Branch getOneOrThrow(Long id) {
        return branchRepository.findById(id).orElseThrow(ResourceNotFoundException::new);
    }


    private void checkCodeAndNameAreFree(BranchRequest request, Long ownId) {
        boolean codeTaken = branchRepository.findByCodeIgnoringCase(request.getCode())
                .filter(other -> !other.getId().equals(ownId))
                .isPresent();
        if (codeTaken) {
            throw new ConflictException(ErrorCode.BRANCH_CODE_TAKEN, "code", BranchConstant.CODE_TAKEN);
        }
        boolean nameTaken = branchRepository.findByNameIgnoringCase(request.getName())
                .filter(other -> !other.getId().equals(ownId))
                .isPresent();
        if (nameTaken) {
            throw new ConflictException(ErrorCode.BRANCH_NAME_TAKEN, "name", BranchConstant.NAME_TAKEN);
        }
    }

    private void mapData(Branch branch, BranchRequest request) {
        branch.setCode(request.getCode());
        branch.setName(request.getName());
        branch.setNameEn(request.getNameEn());
        branch.setPhone(request.getPhone());
        branch.setAddress(request.getAddress());
        branch.setCity(request.getCity());
    }

    private BranchResponse toResponse(Branch branch) {
        long employeeCount = countActiveEmployees(List.of(branch)).getOrDefault(branch.getId(), 0L);
        return BranchResponse.from(branch, employeeCount);
    }

    private Map<Long, Long> countActiveEmployees(List<Branch> branches) {
        if (branches.isEmpty()) {
            return Map.of();
        }
        List<Long> branchIds = branches.stream().map(Branch::getId).toList();
        return employeeBranchRepository.countActiveEmployees(branchIds).stream()
                .collect(Collectors.toMap(BranchEmployeeCount::getBranchId, BranchEmployeeCount::getEmployeeCount));
    }

    private static void checkSortFields(Sort sort) {
        for (Sort.Order order : sort) {
            if (!BranchConstant.SORT_FIELDS.contains(order.getProperty())) {
                throw new ValidationFailedException("sort", BranchConstant.SORT_INVALID);
            }
        }
    }

    private static Pageable withIdTieBreak(Pageable pageable) {
        Sort sort = pageable.getSort().and(Sort.by(ID));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
