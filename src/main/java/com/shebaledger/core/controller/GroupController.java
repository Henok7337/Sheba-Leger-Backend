package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.CreateGroupRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.entity.Location;
import com.shebaledger.core.repository.LocationRepository;
import com.shebaledger.core.repository.MemberRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import com.shebaledger.core.dto.response.GroupPerformanceResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;


@RestController
@RequestMapping("/v1/groups")
public class GroupController {

    private final VSLAGroupRepository groupRepository;
    private final LocationRepository locationRepository;
    private final MemberRepository memberRepository;

    @Autowired
    public GroupController(VSLAGroupRepository groupRepository,
                           LocationRepository locationRepository,
                           MemberRepository memberRepository) {
        this.groupRepository = groupRepository;
        this.locationRepository = locationRepository;
        this.memberRepository = memberRepository;
    }


    @PostMapping
    public ResponseEntity<ApiResponse<VSLAGroup>> createGroup(@Valid @RequestBody CreateGroupRequest req) {
        Location location = locationRepository.findById(req.getLocationId())
                .orElseThrow(() -> new IllegalArgumentException("Location not found with ID: " + req.getLocationId()));

        if (!location.getTenantId().equals(req.getTenantId())) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Location ID " + req.getLocationId() + " does not belong to tenant ID " + req.getTenantId()));
        }

        String resolvedGroupName = (req.getGroupName() == null || req.getGroupName().trim().isEmpty())
                ? "Group - " + UUID.randomUUID().toString().substring(0, 8)
                : req.getGroupName();

        BigDecimal resolvedShareValue = req.getShareValue() != null ? req.getShareValue()
                : (location.getShareValue() != null ? location.getShareValue() : BigDecimal.valueOf(100));

        BigDecimal resolvedInterestRate = req.getInterestRate() != null ? req.getInterestRate()
                : (location.getInterestRate() != null ? location.getInterestRate() : BigDecimal.valueOf(10));

        VSLAGroup group = VSLAGroup.builder()
                .location(location)
                .groupName(resolvedGroupName)
                .shareValue(resolvedShareValue)
                .interestRate(resolvedInterestRate)
                .totalCapital(BigDecimal.ZERO)
                .status(VSLAGroup.GroupStatus.ACTIVE)
                .build();

        VSLAGroup savedGroup = groupRepository.save(group);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Group created successfully", savedGroup));
    }


    @GetMapping("/{id}")
    public ResponseEntity<VSLAGroup> getGroupById(@PathVariable UUID id) {
        return groupRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }


    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllGroups(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) UUID locationId
    ) {
        List<VSLAGroup> groups;
        if (tenantId != null && locationId != null) {
            groups = groupRepository.findByLocationIdAndTenantId(locationId, tenantId);
        } else if (tenantId != null) {
            groups = groupRepository.findByLocationTenantId(tenantId);
        } else if (locationId != null) {
            groups = groupRepository.findByLocationId(locationId);
        } else {
            groups = groupRepository.findAll();
        }

        List<Map<String, Object>> result = groups.stream().map(g -> {
            List<Member> members = memberRepository.findByGroup_Id(g.getId());
            List<Map<String, Object>> memberList = members.stream().map(m -> {
                Map<String, Object> mv = new LinkedHashMap<>();
                mv.put("id", m.getId());
                mv.put("identityUserId", m.getIdentityUserId());
                mv.put("fullName", m.getFullName());
                mv.put("totalSavings", m.getTotalSavings());
                mv.put("totalShares", m.getTotalShares());
                return mv;
            }).toList();

            Map<String, Object> gm = new LinkedHashMap<>();
            gm.put("id", g.getId());
            gm.put("groupName", g.getGroupName());
            gm.put("status", g.getStatus());
            gm.put("shareValue", g.getShareValue());
            gm.put("interestRate", g.getInterestRate());
            gm.put("totalCapital", g.getTotalCapital());
            gm.put("location", g.getLocation());
            gm.put("members", memberList);
            return gm;
        }).toList();

        return ResponseEntity.ok(result);
    }


    @GetMapping("/status/{status}")
    public ResponseEntity<List<VSLAGroup>> getGroupsByStatus(
            @PathVariable VSLAGroup.GroupStatus status) {
        List<VSLAGroup> groups = groupRepository.findByStatus(status);
        return ResponseEntity.ok(groups);
    }



    @GetMapping("/location/{locationId}")
    public ResponseEntity<List<VSLAGroup>> getGroupsByLocation(@PathVariable UUID locationId) {
        List<VSLAGroup> groups = groupRepository.findByLocationId(locationId);
        return ResponseEntity.ok(groups);
    }
    @GetMapping("/tenant/{tenantId}")
    public ResponseEntity<List<VSLAGroup>> getGroupsByTenant(@PathVariable UUID tenantId) {
        // Find all locations for the tenant
        List<Location> locations = locationRepository.findByTenantId(tenantId);

        // Extract location IDs
        List<UUID> locationIds = locations.stream()
                .map(Location::getId)
                .toList();


        List<VSLAGroup> groups = groupRepository.findAll().stream()
                .filter(group -> locationIds.contains(group.getLocation().getId()))
                .toList();

        return ResponseEntity.ok(groups);
    }
}