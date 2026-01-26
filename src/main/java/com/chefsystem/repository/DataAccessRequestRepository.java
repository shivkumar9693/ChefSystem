package com.chefsystem.repository;

import com.chefsystem.entity.DataAccessRequest;
import com.chefsystem.admin.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DataAccessRequestRepository extends JpaRepository<DataAccessRequest, Long> {

        List<DataAccessRequest> findByUserOrderByRequestedAtDesc(User user);

        List<DataAccessRequest> findByUserAndStatusOrderByRequestedAtDesc(
                        User user,
                        DataAccessRequest.RequestStatus status);

        List<DataAccessRequest> findByStatusOrderByRequestedAtAsc(
                        DataAccessRequest.RequestStatus status);

        boolean existsByUserAndRequestTypeAndStatusIn(
                        User user,
                        DataAccessRequest.RequestType requestType,
                        List<DataAccessRequest.RequestStatus> statuses);

        List<DataAccessRequest> findAllByOrderByRequestedAtDesc();
}
