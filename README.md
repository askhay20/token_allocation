# Hospital OPD Scheduling & Token Management System
A backend system designed to manage outpatient department (OPD) scheduling with dynamic token allocation, prioritization, and real-world operational edge cases.

## API Design

### 1. Book Token
**POST /tokens/book**

Allocates a token for a patient. Handles slot capacity, prioritization, reallocation, emergency overrides, and waitlisting.

**Request**
```json
{
  "patientId": 101,
  "doctorId": 1,
  "slotId": 1,
  "sourceType": "ONLINE_BOOKING"
}

**Response**
{
  "id": 12,
  "patientId": 101,
  "doctorId": 1,
  "slotId": 2,
  "sourceType": "ONLINE_BOOKING",
  "priority": 4,
  "status": "BOOKED",
  "createdAt": "2026-02-04T10:15:30"
}
```

### 2. Cancel Token
POST /tokens/cancel/{tokenId}
Cancels a booked token and promotes a waitlisted patient if available.

### 3. Mark Patient Delayed
POST /tokens/delay/{tokenId}
Marks a booked token as delayed (execution-time event). Slot capacity remains unchanged.

## DATA SCHEME:
Token 
| Field      | Type      | Description                         |
| ---------- | --------- | ----------------------------------- |
| id         | Long      | Token ID                            |
| patientId  | Long      | Patient                             |
| doctorId   | Long      | Doctor                              |
| slotId     | Long      | Slot (nullable)                     |
| sourceType | Enum      | Booking source                      |
| priority   | Integer   | Derived priority                    |
| status     | Enum      | CREATED, BOOKED, DELAYED, CANCELLED |
| createdAt  | Timestamp | Creation time                       |


TimeSlot
| Field        | Type    | Description         |
| ------------ | ------- | ------------------- |
| id           | Long    | Slot ID             |
| doctorId     | Long    | Doctor              |
| startTime    | Time    | Start               |
| endTime      | Time    | End                 |
| maxCapacity  | Integer | Max tokens          |
| currentCount | Integer | Assigned            |
| status       | Enum    | OPEN, FULL, DELAYED |


**Doctor**

| Field          | Type   | Description                  |
|----------------|--------|------------------------------|
| id             | Long   | Doctor ID                    |
| name           | String | Doctor name                  |
| specialization | String | Department / specialization  |




## Token Allocation Algorithm

The token allocation engine follows a deterministic, priority-driven workflow to handle real-world OPD variability while enforcing slot capacity constraints.

### Step-by-Step Flow

1. **Validate Request**
   - Check for duplicate active booking for the same patient and doctor.
   - Reject request if an active token already exists.

2. **Determine Priority**
   - Token priority is derived from source type:
     - EMERGENCY (highest)
     - FOLLOW_UP
     - PAID / PRIORITY
     - WALK_IN
     - ONLINE_BOOKING (lowest)

3. **Attempt Slot Allocation**
   - If the requested slot has available capacity:
     - Allocate token to the same slot.
     - Increment slot count.

4. **Reallocation Logic**
   - If the requested slot is full:
     - Search for the next available slot for the same doctor.
     - Allocate token to the earliest available slot.

5. **Emergency Override**
   - Emergency tokens bypass slot capacity constraints.
   - Token is allocated even if the slot is full.

6. **Waitlisting**
   - If no slots are available:
     - Create token with status `CREATED`.
     - Assign no slot (waitlist).

7. **Cancellation Handling**
   - On token cancellation:
     - Free slot capacity.
     - Promote the earliest waitlisted token, if available.

8. **Execution-Time Events**
   - Patient delays are handled by marking token as `DELAYED`.
   - Booking guarantees and slot capacity remain unchanged.



## Prioritization Logic

Tokens are prioritized based on their source to ensure critical patients are handled first while maintaining fairness for regular OPD flow.

### Priority Order (Highest → Lowest)

1. **EMERGENCY**
   - Bypasses slot capacity constraints.
   - Always allocated immediately.

2. **FOLLOW_UP**
   - Given higher priority due to ongoing treatment continuity.

3. **PAID / PRIORITY**
   - Represents paid or fast-track patients.

4. **WALK_IN**
   - Patients physically present at OPD.

5. **ONLINE_BOOKING**
   - Lowest priority due to advance booking nature.

### Priority Application
- Priority is evaluated only during token allocation.
- Once allocated, priority does not change token order within a slot.
- Emergency tokens can override slot capacity, while others cannot.


## Edge Cases Handled

The system is designed to handle common real-world OPD scenarios gracefully without breaking booking guarantees.

### Booking-Time Edge Cases

1. **Slot Capacity Exceeded**
   - When a slot is full, tokens are reallocated to the next available slot.
   - If no slots are available, the patient is added to a waitlist.

2. **Emergency Insertions**
   - Emergency tokens bypass slot capacity constraints.
   - Ensures critical patients are always accommodated.

3. **Duplicate Booking Prevention**
   - A patient cannot have multiple active tokens for the same doctor.
   - Prevents double booking via online + walk-in flows.

### Execution-Time Edge Cases

4. **Patient Delay**
   - If a patient arrives late, the token is marked as `DELAYED`.
   - Slot capacity and waitlist remain unaffected.

5. **Cancellation with Waitlist Promotion**
   - On cancellation, the earliest waitlisted token is promoted automatically.

6. **No Available Slots**
   - Tokens are created with `CREATED` status and no slot assignment.
   - Promoted later when capacity becomes available.



## Failure Handling

The system handles failures gracefully to ensure data consistency and predictable behavior.

### Validation Failures
- Duplicate active bookings for the same patient and doctor are rejected.
- Invalid token or slot IDs result in request failure.

### Slot Allocation Failures
- If a requested slot is full and no alternate slots are available, the token is added to the waitlist.
- Emergency tokens bypass slot capacity checks.

### Cancellation Failures
- Cancelling a non-existent or already cancelled token results in an error.
- Cancellation and waitlist promotion are handled atomically to avoid partial updates.

### Execution-Time Failures
- Only tokens with `BOOKED` status can be marked as delayed.
- Invalid state transitions are rejected.

### Transaction Safety
- Critical operations such as booking, cancellation, and promotion are executed within transactions.
- In case of failure, all changes are rolled back to maintain consistency.



## OPD Day Simulation

A command-line simulation is used to demonstrate the system behavior across a full OPD day involving multiple doctors and real-world scenarios.

### Simulation Overview

The simulation runs automatically at application startup and covers **three doctors** with different OPD loads:

### Doctor 1 – Heavy OPD Load
- Multiple online and walk-in bookings.
- Slot capacity exhaustion leading to reallocation.
- Emergency token insertion overriding slot limits.
- Waitlisted patient creation.
- Token cancellation resulting in automatic waitlist promotion.

### Doctor 2 – Moderate OPD Load
- Combination of walk-in and follow-up patients.
- Slot filling followed by controlled reallocation.
- Patient delay handled as an execution-time event.

### Doctor 3 – Light OPD Load
- Normal online and follow-up bookings.
- Duplicate booking attempt rejected.
- Smooth OPD flow without slot overload.

### Key Behaviors Demonstrated
- Priority-based token allocation
- Slot capacity enforcement
- Dynamic reallocation
- Emergency handling
- Waitlisting and promotion
- Cancellation handling
- Patient delay handling

The simulation logs provide a clear, step-by-step view of system decisions and outcomes.


## Conclusion

The OPD Token Allocation Engine demonstrates a scalable and realistic approach to managing outpatient scheduling under real-world constraints. The system enforces slot capacity limits while dynamically handling prioritization, reallocation, emergencies, cancellations, and execution-time events such as patient delays. By separating booking-time logic from execution-time adjustments, the design remains clean, extensible, and easy to reason about.

Through a full-day simulation involving multiple doctors, the system showcases its ability to adapt to varying OPD loads while maintaining fairness and consistency. The modular architecture, clear service boundaries, and transaction-safe operations make the solution suitable for extension into a production-grade hospital management system.

---

## Future Improvements

The current implementation lays a strong foundation and can be extended further to handle additional real-world scenarios:

- **Doctor Delay Propagation**  
  Automatically shift consultation order when a doctor arrives late or OPD starts late.

- **No-Show Detection and Escalation**  
  Mark delayed patients as `NO_SHOW` after a configurable timeout and promote waitlisted patients.

- **Concurrency Control**  
  Add optimistic locking to prevent race conditions during simultaneous bookings.

- **Configurable Slot Policies**  
  Support variable slot durations and capacity per doctor or specialization.

- **Audit and Reporting**  
  Maintain historical logs for token state transitions and generate OPD utilization reports.

- **Notification System**  
  Notify patients via SMS or app notifications on reallocation, delays, or cancellations.

These enhancements can be added incrementally without altering the core allocation logic.

