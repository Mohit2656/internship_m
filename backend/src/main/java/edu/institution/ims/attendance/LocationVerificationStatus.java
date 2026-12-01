package edu.institution.ims.attendance;

/** Result of comparing submitted coordinates with the approved workplace geofence. */
public enum LocationVerificationStatus {
    VERIFIED,
    OUTSIDE_RADIUS,
    INSUFFICIENT_ACCURACY,
    LOCATION_UNAVAILABLE,
    WORKPLACE_NOT_APPROVED,
    STALE_LOCATION,
    NOT_APPLICABLE
}
