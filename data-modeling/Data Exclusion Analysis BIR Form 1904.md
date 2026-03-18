Data Exclusion Analysis: BIR Form 1904

The removal of specific fields from the database schema is based on the principles of Data Minimization and 3rd Normal Form (3NF) normalization.

The PhilSys Card Number was excluded because it creates redundancy; the ID_Information table already captures various ID types, and a dedicated column would result in excessive null values for those using other identifiers. 

Regarding the foreign-specific fields:

Country of Residence was removed as the system assumes local tax residency for RDO jurisdiction.

Taxpayer's Name in the foreign section was deleted to avoid data duplication, as the Master table already stores this.

Principal Foreign Address was identified as a transitive dependency that does not impact local tax liability.

Date of Arrival in the Philippines was rejected because it is a transactional immigration detail rather than a permanent identity attribute.

These adjustments ensure the database remains lean, reduces storage of non-essential "null" data, and focuses strictly on BIR administrative requirements.

