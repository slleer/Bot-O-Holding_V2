package com.botofholding.api.Repository;

import com.botofholding.contract.DTO.Response.AutoCompleteProjection;
import com.botofholding.api.Domain.Entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ContainerItemRepository extends JpaRepository<ContainerItem, Long> {

    Optional<ContainerItem> findByContainerAndItem(Container container, Item item);

    /**
     * Fetch all containerItems for a user's active container.
     * @param prefix the prefix to search for
     * @param user the user making the request who owns the container
     * @param pageable the pagination information
     * @return a list of containerItems that match the prefix and belong to the user's active container
     */
    @Query("SELECT ci FROM BohUser u JOIN u.primaryContainer pc JOIN pc.containerItems ci JOIN ci.item i " +
            "WHERE u = :user AND LOWER(i.itemName) LIKE CONCAT(LOWER(:prefix), '%') " +
            "ORDER BY ci.lastModifiedDateTime DESC")
    List<ContainerItem> findAllFromActiveContainerForUser(@Param("prefix") String prefix, @Param("user") BohUser user, Pageable pageable);

    /**
     * Fetch all parent containerItems for a user's active container.
     * @param prefix the prefix to search for
     * @param user the user making the request who owns the container
     * @param pageable the pagination information
     * @return a list of parent containerItems that match the prefix and belong to the user's active container
     */
    @Query("SELECT ci FROM BohUser u JOIN u.primaryContainer pc JOIN pc.containerItems ci JOIN ci.item i " +
            "WHERE u = :user AND LOWER(i.itemName) LIKE CONCAT(LOWER(:prefix), '%') " +
            "AND i.parent = true " +
            "ORDER BY ci.lastModifiedDateTime DESC")
    List<ContainerItem> findAllParentsFromActiveContainer(@Param("prefix") String prefix, @Param("user") BohUser user, Pageable pageable);

    @Query(value = """
            WITH ItemPath AS (
                -- Anchor: items at the root of the container
                SELECT
                    ci.id,
                    ci.quantity,
                    ci.user_note,
                    i.name,
                    CAST(i.name AS VARCHAR(MAX)) AS full_path,
                    i.is_parent
                FROM
                    container_items ci
                JOIN
                    items i ON ci.item_id = i.id
                WHERE
                    ci.container_id = (SELECT primary_container_id FROM users WHERE owner_id = :userId)
                    AND ci.parent_container_item_id IS NULL
            
                UNION ALL
            
                -- Recursive member: children of items already in the path
                SELECT
                    child.id,
                    child.quantity,
                    child.user_note,
                    child_item.name,
                    CAST(parent.full_path + ' > ' + child_item.name AS VARCHAR(MAX)),
                    child_item.is_parent
                FROM
                    container_items child
                JOIN
                    items child_item ON child.item_id = child_item.id
                JOIN
                    ItemPath parent ON child.parent_container_item_id = parent.id
            )
            SELECT TOP 25
                ip.id AS id,
                ip.full_path AS label,
                CONCAT('[id:', ip.id, '] ', COALESCE('x' + CAST(ip.quantity AS VARCHAR) + ' ', ''), COALESCE(ip.user_note, '')) AS description
            FROM ItemPath ip
            WHERE (:parentsOnly = 0 OR ip.is_parent = 1)
              AND LOWER(ip.full_path) LIKE LOWER(CONCAT('%', :prefix, '%'))
            ORDER BY label
            """, nativeQuery = true)
    List<AutoCompleteProjection> findAutocompleteItems(
            @Param("prefix") String prefix,
            @Param("userId") Long userId,
            @Param("parentsOnly") boolean parentsOnly);

    default List<AutoCompleteProjection> findItemsForAutocomplete(String prefix, Long userId) {
        return findAutocompleteItems(prefix, userId, false);
    }

    default List<AutoCompleteProjection> findParentItemsForAutocomplete(String prefix, Long userId) {
        return findAutocompleteItems(prefix, userId, true);
    }

}