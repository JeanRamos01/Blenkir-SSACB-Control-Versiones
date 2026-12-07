# PostgreSQL backup and recovery

## Operating policy

The repository does not establish which PostgreSQL provider or service tier is used by a production deployment, nor whether provider-managed backups are enabled. Verify the deployed service's backup configuration, point-in-time recovery window, restore procedure, and cost with its owner; hosting the database on Render alone is not evidence that recoverable backups exist.

Until an approved production policy is recorded, use this as a minimum operational target:

- Take an encrypted logical backup at least once every 24 hours and before schema deployments or other high-risk maintenance.
- Retain at least 30 daily recovery points in storage separate from the database service. Keep a second protected copy if institutional policy permits.
- Restrict backup and restore access to designated operators. Do not store database credentials in scripts, this repository, or backup files.
- Test a restore into an isolated PostgreSQL instance at least monthly and after changing the backup method. Record the date, backup identifier, PostgreSQL versions, checks performed, and measured recovery time.
- Set and approve explicit recovery-point and recovery-time objectives with the institution. These recommendations are not evidence that those objectives are met.

## Create a logical backup (PowerShell)

Install PostgreSQL client tools compatible with the server. Set `DB_URL`, `DB_PASSWORD`, and `BACKUP_DIR` in the operator's secure environment, then run:

```powershell
$ErrorActionPreference = 'Stop'
$env:PGPASSWORD = $env:DB_PASSWORD
$backupFile = Join-Path $env:BACKUP_DIR ("ssacb-{0:yyyyMMdd-HHmmss}.dump" -f [DateTime]::UtcNow)

pg_dump --format=custom --no-owner --no-acl --file $backupFile $env:DB_URL
if ($LASTEXITCODE -ne 0) {
    throw "pg_dump failed with exit code $LASTEXITCODE"
}

Get-FileHash -Algorithm SHA256 $backupFile
Remove-Item Env:\PGPASSWORD
```

Copy the dump and its SHA-256 record to the approved protected backup location. Configure the scheduled job to alert on non-zero exit codes, missing daily backups, or failed integrity checks, and to enforce the approved retention policy in that backup location. Do not implement retention by deleting files from an unresolved or shared path.

## Restore and validate

1. Declare the incident, identify the approved recovery point, and preserve the current database state for investigation. Stop application writes before any production recovery.
2. Verify the dump's checksum and inspect its contents with `pg_restore --list <backup-file>`.
3. Create a new, isolated PostgreSQL database using the approved recovery target. Confirm the target database name and server before restoring; do not restore over a live database as a test.
4. Restore the dump without destructive cleanup flags:

   ```powershell
   $ErrorActionPreference = 'Stop'
   $env:PGPASSWORD = $env:RESTORE_DB_PASSWORD
   pg_restore --verbose --no-owner --no-acl --dbname $env:RESTORE_DB_URL $backupFile
   if ($LASTEXITCODE -ne 0) {
       throw "pg_restore failed with exit code $LASTEXITCODE"
   }
   Remove-Item Env:\PGPASSWORD
   ```

5. On the isolated copy, verify table counts and key relationships for students, enrollments, grades, payments, cash movements, audit entries, and `flyway_schema_history`. Confirm representative historical records and payment reversals; do not modify or fabricate records to make validation pass.
6. Start a compatible application instance against the isolated database and run the approved smoke tests. Confirm authentication, role boundaries, student/guardian access, academic queries, finance balances, and report exports.
7. Record the restore duration and validation results. Obtain explicit institutional approval before redirecting production traffic to any recovered database.

Keep credentials in the secure execution environment only. Never commit backup files, checksums containing secret material, production connection strings, or `.env` files.
