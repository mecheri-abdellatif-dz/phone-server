# High Availability (HA) Testing Guide

This document explains how to validate the HA (High Availability) failover behavior without needing a physical second phone. The tests use the existing mock server (`tests/dashboard-mock/`) to simulate a two-phone cluster.

## Overview

The HA system in Phone Server works as follows:

- **Leader election**: The online cluster member with the smallest ID becomes the leader.
- **App placement**: Apps marked as HA run on the leader.
- **Failover**: When the leader goes offline, the next smallest online ID becomes the new leader, and HA apps start there.
- **Single-phone clusters**: HA is inactive when only one phone is online.

## Running the Tests

### Unit Tests (JVM)

```bash
# Run all Cluster tests including new HA tests
source tools/dev.sh && ./gradlew testDebugUnitTest --tests "dev.phoneserver.ClusterTest"

# Run specific HA test
source tools/dev.sh && ./gradlew testDebugUnitTest --tests "dev.phoneserver.ClusterTest.haLeaderIsSmallestOnlineId"
source tools/dev.sh && ./gradlew testDebugUnitTest --tests "dev.phoneserver.ClusterTest.haLeaderElectionAfterFailover"
source tools/dev.sh && ./gradlew testDebugUnitTest --tests "dev.phoneserver.ClusterTest.haAppPlacementSyncAcrossFailover"
source tools/dev.sh && ./gradlew testDebugUnitTest --tests "dev.phoneserver.ClusterTest.haStatePersistenceAcrossFailover"
```

### Integration Tests (Node.js)

```bash
# Run all dashboard mock tests including new HA tests
node --test tests/dashboard-mock.test.cjs

# Run specific HA test
node --test tests/dashboard-mock.test.cjs --test-name-pattern="HA:"
```

## Test Scenarios

### 1. Leader Election (`haLeaderIsSmallestOnlineId`)

Verifies that the leader is always the online member with the lexicographically smallest ID.

```kotlin
@Test fun haLeaderIsSmallestOnlineId() {
    assertEquals("aaaaaaaaaaaaaaaa", HaCore.leader(listOf("aaaaaaaaaaaaaaaa", "bbbbbbbbbbbbbbbb", "cccccccccccccccc")))
    assertEquals("bbbbbbbbbbbbbbbb", HaCore.leader(listOf("bbbbbbbbbbbbbbbb", "cccccccccccccccc")))
    assertNull(HaCore.leader(emptyList()))
}
```

### 2. Failover Simulation (`haLeaderElectionAfterFailover`)

Simulates a 3-phone cluster where phones go offline one by one, verifying the leader changes correctly.

```kotlin
@Test fun haLeaderElectionAfterFailover() {
    var online = listOf("aaaaaaaaaaaaaaaa", "bbbbbbbbbbbbbbbb", "cccccccccccccccc")
    assertEquals("aaaaaaaaaaaaaaaa", HaCore.leader(online))  // 'a' is leader

    online = listOf("bbbbbbbbbbbbbbbb", "cccccccccccccccc")   // 'a' offline
    assertEquals("bbbbbbbbbbbbbbbb", HaCore.leader(online))  // 'b' becomes leader

    online = listOf("cccccccccccccccc")                       // 'b' offline
    assertEquals("cccccccccccccccc", HaCore.leader(online))  // 'c' becomes leader
}
```

### 3. App Placement Sync (`haAppPlacementSyncAcrossFailover`)

Verifies that HA apps follow the leader across failover events.

### 4. State Persistence (`haStatePersistenceAcrossFailover`)

Ensures the HA apps configuration persists regardless of membership changes.

### 5. Mock Cluster Two Phones (`HA: mock cluster has two phones...`)

The mock server creates a cluster with:
- **self** (`p7c1e0a2b9d4`) - online (this phone)
- **den** (`q3f8d2c6e1a7`) - online
- **garage** (`r9b4a7e3c2f5`) - offline

Since `p` < `q` lexicographically, **self is the initial leader**.

### 6. Failover Promotion (`HA: failover promotes next smallest...`)

Simulates the leader (self) going offline by setting `server.state.self.online = false`. The test verifies:
- den (`q3f8d2c6e1a7`) becomes the new leader
- `isLeader` becomes `false` for self

### 7. HA Apps Auto-Start (`HA: HA apps auto-start on new leader...`)

Tests the full flow:
1. Mark jellyfin as HA on the leader (self)
2. Verify HA status shows jellyfin as enabled
3. Simulate failover (self goes offline)
4. Verify den becomes leader
5. Verify HA apps list persists
6. In real implementation, `Ha.watch()` on den would enable jellyfin

### 8. Single Phone Inactive (`HA: cluster with single phone...`)

Verifies HA is inactive (`inCluster: false`) when only one phone is online.

## Manual Validation with the Mock Server

You can also manually test HA scenarios by running the mock server and using the dashboard:

```bash
# Start the mock server
node tests/dashboard-mock/server.cjs

# Open in browser
# http://127.0.0.1:8787  (password: demo)
```

### Manual Failover Test Steps

1. **Navigate to Cluster page** → See two phones (self + den) both online
2. **Click "How failover works"** → Read the guide
3. **Go to HA section** → Shows "Leader: self (this phone) · 2 phones online"
4. **Enable HA for an app** (e.g., jellyfin) → Click "Make HA"
5. **Simulate failover**: In another terminal, or by modifying the mock:
   ```javascript
   // In browser console or a test script
   // The mock doesn't expose a direct "go offline" API, but you can:
   // 1. Stop the mock server
   // 2. Modify fixtures.cjs to make self offline by default
   // 3. Restart and verify den is leader
   ```

## Extending the Mock for More Realistic Failover

To test the full HA app start/stop cycle, you would need to enhance the mock server in `tests/dashboard-mock/server.cjs`:

1. **Add `/api/ha` endpoint simulation** that returns different leader based on member online status
2. **Simulate `Ha.watch()` behavior** - when a phone becomes leader, enable its HA apps
3. **Track app state per phone** - installed/enabled/disabled per member

Example enhancement for `fixtures.cjs`:
```javascript
// In createPhone(), add:
haApps: new Set(),

// In server.cjs, enhance the 'ha' route:
if (action === 'ha') {
  const onlineMembers = [cluster.self, ...cluster.members].filter(p => p.online);
  const leader = onlineMembers.length > 1
    ? onlineMembers.reduce((a, b) => a.id < b.id ? a : b).id
    : null;
  return send(res, {
    inCluster: onlineMembers.length > 1,
    members: onlineMembers.length,
    leader,
    isLeader: leader === cluster.self.id,
    apps: Array.from(cluster.self.config.haApps || []).map(id => ({
      id, name: id, installed: true, enabled: true
    }))
  });
}
```

## Key HA Logic to Verify

| Scenario | Expected Behavior |
|----------|-------------------|
| 2+ phones online, smallest ID = self | `isLeader: true`, HA apps run on self |
| Leader (self) goes offline | Next smallest ID becomes leader, `isLeader: false` for self |
| HA app marked on leader | App enabled on leader, disabled on others |
| Failover occurs | New leader runs `Ha.watch()`, enables HA apps |
| Single phone online | `inCluster: false`, HA inactive |
| Former leader comes back online | If its ID is smallest, it becomes leader again |

## CI Integration

The HA tests run automatically in CI:

- **JVM tests**: `./gradlew testDebugUnitTest` (includes ClusterTest HA tests)
- **Node tests**: `node --test tests/*.test.cjs` (includes dashboard-mock HA tests)

Both must pass for a successful build.

## Troubleshooting

### Tests Fail: "No such mock endpoint" for `/api/ha`

Ensure `server.cjs` has the `ha` route handler. The mock already implements it using the cluster state from `fixtures.cjs`.

### Leader Not Changing After Failover

The mock server caches cluster state. To simulate failover in a test, you must mutate `server.state.self.online = false` and `server.state.members[].online = false` before calling `/api/ha`.

### HA Apps Not Showing in Mock

The mock's `ha` route reads from `cluster.self.config.haApps`. Ensure you're adding to the correct phone's config:
```javascript
server.state.self.config.haApps.add('jellyfin')
```

## Future Improvements

- [ ] Add mock support for `Ha.watch()` app enable/disable simulation
- [ ] Add per-phone app state tracking in mock (installed/enabled per member)
- [ ] Add integration test for app move/placement across failover
- [ ] Add test for "never stops a running app" safety guarantee (Ha.kt line 13)