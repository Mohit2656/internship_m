package edu.institution.ims.dashboard;

import edu.institution.ims.dashboard.dto.*;
import edu.institution.ims.internship.*;
import edu.institution.ims.user.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import java.util.*;

public interface DashboardAnalyticsRepository extends Repository<User, Long> {
    @Query("""
            select o.source as value, count(o.id) as count
            from InternshipOnboarding o join o.student u left join o.internshipDetails d
            where u.role = :role and u.active = true
              and o.workflowStatus <> edu.institution.ims.internship.WorkflowStatus.NOT_SECURED
              and (d.id is null or (d.deletedAt is null and (d.lifecycleStatus is null or d.lifecycleStatus <> 'TERMINATED_EARLY')))
              and (:sessionId is null or u.academicSessionId = :sessionId)
              and o.source is not null
            group by o.source
            """)
    List<EnumCountProjection> sourceCounts(Role role, Long sessionId);

    @Query("""
            select d.companyType as value, count(d.id) as count
            from InternshipDetails d join d.onboarding o join o.student u
            where u.role = :role and u.active = true
              and d.deletedAt is null and (d.lifecycleStatus is null or d.lifecycleStatus <> 'TERMINATED_EARLY')
              and (:sessionId is null or u.academicSessionId = :sessionId)
              and d.companyType is not null
            group by d.companyType
            """)
    List<EnumCountProjection> companyTypeCounts(Role role, Long sessionId);

    @Query("""
            select d.internshipMode as value, count(d.id) as count
            from InternshipDetails d join d.onboarding o join o.student u
            where u.role = :role and u.active = true
              and d.deletedAt is null and (d.lifecycleStatus is null or d.lifecycleStatus <> 'TERMINATED_EARLY')
              and (:sessionId is null or u.academicSessionId = :sessionId)
              and d.internshipMode is not null
            group by d.internshipMode
            """)
    List<EnumCountProjection> modeCounts(Role role, Long sessionId);

    @Query("""
            select count(o.id) as total,
              sum(case when d.id is not null and d.stipendPerMonth > 0 then 1 else 0 end) as paid,
              sum(case when d.id is not null and d.stipendPerMonth = 0 then 1 else 0 end) as unpaid,
              avg(case when d.id is not null and d.stipendPerMonth > 0 then d.stipendPerMonth else null end) as averagePaidMonthlyStipend
            from InternshipOnboarding o join o.student u left join o.internshipDetails d
            where u.role = :role and u.active = true
              and o.workflowStatus <> edu.institution.ims.internship.WorkflowStatus.NOT_SECURED
              and (d.id is null or (d.deletedAt is null and (d.lifecycleStatus is null or d.lifecycleStatus <> 'TERMINATED_EARLY')))
              and (:sessionId is null or u.academicSessionId = :sessionId)
            """)
    StipendProjection stipend(Role role, Long sessionId);

    @Query("""
            select d.fullTimeEmploymentOffered as value, count(d.id) as count
            from InternshipDetails d join d.onboarding o join o.student u
            where u.role = :role and u.active = true
              and d.deletedAt is null and (d.lifecycleStatus is null or d.lifecycleStatus <> 'TERMINATED_EARLY')
              and (:sessionId is null or u.academicSessionId = :sessionId)
              and d.fullTimeEmploymentOffered is not null
            group by d.fullTimeEmploymentOffered
            """)
    List<BooleanCountProjection> fullTimeEmploymentCounts(Role role, Long sessionId);

    @Query("""
            select min(trim(d.companyName)) as companyName, count(distinct u.id) as studentCount
            from InternshipDetails d join d.onboarding o join o.student u
            where u.role = :role and u.active = true
              and d.deletedAt is null and (d.lifecycleStatus is null or d.lifecycleStatus <> 'TERMINATED_EARLY')
              and (:sessionId is null or u.academicSessionId = :sessionId)
              and d.companyName is not null and trim(d.companyName) <> ''
            group by upper(trim(d.companyName))
            order by count(distinct u.id) desc, min(trim(d.companyName)) asc
            """)
    List<TopCompanyProjection> topCompanies(Role role, Pageable pageable, Long sessionId);
}
