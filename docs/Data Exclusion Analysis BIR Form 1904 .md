DETAILED FORM ANALYSIS: BIR FORM 1904

This analysis outlines the final selection of variables for the normalized 
database, justifying the exclusion of specific fields and the architectural 
decisions regarding date and address compression.

I. INCLUDED VARIABLES (LOGICAL SCHEMA)

The system is designed around five core entities to maintain 3rd Normal 
Form (3NF):

1. Taxpayer_Info: 
   tin_id, full_name, suffix, mother_name, 
   father_name, gender, civil_status, birth_date, birth_place, 
   local_address, contact_no, email.

2. ID_Information: 
   id_number, tin_id (FK), id_type, id_effective, id_expiry.

3. Registration_Details: 
   reg_id, tin_id (FK), agent_tin (FK), reg_date, rdo_code, 
   taxpayer_type, purpose.

4. Agent_Information: 
   agent_tin, agent_name, agent_rdo, agent_address, agent_contact, 
   agent_email.

5. Spouse_Information: 
   spouse_tin, tin_id (FK), spouse_name, employment.

II. EXCLUDED ATTRIBUTES ANALYSIS

Seven specific attributes from the original paper form were rejected to adhere 
to the principles of Data Minimization and efficiency:

1. PhilSys Card Number: 
   Rejected because the ID_Information table already captures the National ID 
   as a generic entry. A separate column would create unnecessary null values 
   for those using other IDs.

2. Country of Residence: 
   Excluded because the system scope is restricted to local tax residency for 
   RDO jurisdiction; a global field is redundant for domestic registration.

3. Foreign Taxpayer Name: 
   Removed to avoid data duplication. The primary name fields in the Master 
   table already store this information.

4. Principal Foreign Address: 
   Identified as a transitive dependency that does not impact local tax 
   liability or RDO assignment.

5. Date of Arrival in the Philippines: 
   Rejected as it is a transactional immigration detail rather than a 
   permanent identity attribute.

6. Spouse Employer Name: 
   Omitted to reduce the collection of non-essential third-party data that 
   does not affect the registrant's TIN eligibility.

7. Spouse Employer TIN: 
   Excluded for the same reason as the employer name; it adds unnecessary 
   complexity and cognitive load to a one-time registration process.

III. TECHNICAL COMPRESSION RATIONALE

1. NAME COMPRESSION (TEXT DATA TYPE)
Rather than maintaining separate columns for First Name, Middle Name, Last Name, and Suffix, the system utilizes a single consolidated Taxpayer Name field. This approach ensures Consistency across all records by providing a unified string format for indexing and search. It eliminates data redundancy and prevents formatting errors that occur during manual concatenation. By storing the full identity in a single object, the system can more efficiently execute keyword searches and sort alphabetical lists without the overhead of joining multiple string fragments.

2. DATE COMPRESSION (DATE DATA TYPE)
Instead of splitting dates into separate Day, Month, and Year columns, the 
system utilizes the single DATE data type. This "compresses" the data into a 
single object which provides superior Data Integrity. It prevents invalid 
entries (such as February 30) and allows the system to use built-in SQL 
functions to extract years for searching or calculate age automatically 
without manual arithmetic.

3. ADDRESS, MUNICIPALITY, AND ZIP CODE COMPRESSION (TEXT DATA TYPE)
The local_address and agent_address use the TEXT type to consolidate house 
numbers, streets, municipalities, and zip codes into one field. This 
accommodates the high variability of Philippine addresses. Since these 
components are strictly descriptive for this project and not used for 
separate mathematical calculations, keeping them in a single, high-capacity 
field prevents data truncation and simplifies the user interface by 
reducing the number of input boxes.

