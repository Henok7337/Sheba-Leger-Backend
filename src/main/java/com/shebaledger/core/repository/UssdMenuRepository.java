package com.shebaledger.core.repository;

import com.shebaledger.core.entity.UssdMenu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UssdMenuRepository extends JpaRepository<UssdMenu, UUID> {
    List<UssdMenu>      findByActiveTrue();
    List<UssdMenu>      findByParentMenuKeyIsNullAndActiveTrueOrderBySortOrderAsc();
    List<UssdMenu>      findByParentMenuKeyAndActiveTrue(String parentKey);
    Optional<UssdMenu>  findByMenuKey(String menuKey);
}
