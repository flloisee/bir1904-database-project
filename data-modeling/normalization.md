|UNF||||||||||||||||||||||||||||||
|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|-|
|PRIMARY KEY|||||||||||||||||||||COMPOSITE KEY|||||||||
|tin\_id|reg\_date|rdo\_code|taxpayer\_type|last\_name|first\_name|middle\_name|suffix|birth\_date|birth\_place|local\_address|gender|civil\_status|contact\_no|email|mother\_name|father\_name|id\_type|id\_number|id\_effective|id\_expiry|spouse\_employment|spouse\_name|spouse\_tin|purpose|agent tin|agent\_rdo|agent\_address|agent\_contact\_no|agent\_email|
|123-456-789-000|15/03/2024|043|E.O. 98 (Non-Resident)|Cruz|Bautista|Jose|Jr.|15/06/2025|Manila|45 Emerald Ave, Ortigas, Pasig|M|S|0917-111-2222|[j.cruz@email.com](mailto:j.cruz@email.com)|Elena Bautista|Jose Aliw Cruz Sr.|UMID|CRN-0111-2222333-4|10/01/2020|10/01/2030|Employed|Maria Clara Dela Cruz|444-555-666-000|B|111-222-333-000|043|789 Cubao, QC|0920-111-2222|tax.help@firm.ph|
||||||||||||||||||Passport|P1234123B|25/12/2022|25/12/2032||||||||||
|987-654-321-000|20/01/2025|050|One-Time Taxpayer (Donor)|Garcia|Santos|Maria Elena|N/A|05/12/1992|Batangas City|12 V. Luna, Pinyahan, QC|F|M|0918-333-4444,|[m.santos@email.com](mailto:m.santos@email.com)|Rosa Garcia|Roberto Santos|Passport|P1234567B|15/05/2022|15/05/2032|N/A|N/A|N/A|I|N/A|N/A|N/A|N/A|N/A|
||||||||||||||||||Driver's License|N01-99-1234|01/09/2023|01/09/2033||||||||||
|||||||||||||||||||||||||||||||
|1NF||||||||||||||||||||||||||||||
|tin\_id|reg\_year|rdo\_code|taxpayer\_type|last\_name|first\_name|middle\_name|suffix|birth\_date|birth\_place|local\_address|gender|civil\_status|contact\_no|email|mother\_name|father\_name|id\_type|id\_number|id\_effective|id\_expiry|spouse\_employment|spouse\_name|spouse\_tin|purpose|agent tin|agent\_rdo|agent\_address|agent\_contact\_no|agent\_email|
|123-456-789-000|15/03/2024|043|E.O. 98 (Non-Resident)|Cruz|Bautista|Jose|Jr.|15/06/2025|Manila|45 Emerald Ave, Ortigas, Pasig|M|S|0917-111-2222|[j.cruz@email.com](mailto:j.cruz@email.com)|Elena Bautista|Jose Aliw Cruz Sr.|UMID|CRN-0111-2222333-4|10/01/2020|10/01/2030|Employed|Maria Clara Dela Cruz|444-555-666-000|B|111-222-333-000|043|789 Cubao, QC|0920-111-2222|tax.help@firm.ph|
|123-456-789-000|15/03/2024|043|E.O. 98 (Non-Resident)|Cruz|Bautista|Jose|Jr.|15/06/2025|Manila|46 Emerald Ave, Ortigas, Pasig|M|S|0917-111-2222|[j.cruz@email.com](mailto:j.cruz@email.com)|Elena Bautista|Jose Aliw Cruz Sr.|Passport|P1234123B|25/12/2022|25/12/2032|Employed|Maria Clara Dela Cruz|444-555-666-001|B|111-222-333-001|043|790 Cubao, QC|0920-111-2222|tax.help@firm.ph|
|987-654-321-000|20/01/2025|050|One-Time Taxpayer (Donor)|Garcia|Santos|Maria Elena|N/A|05/12/1992|Batangas City|12 V. Luna, Pinyahan, QC|F|M|0918-333-4444,|[m.santos@email.com](mailto:m.santos@email.com)|Rosa Garcia|Roberto Santos|Passport|P1234567B|15/05/2022|15/05/2032|N/A|N/A|N/A|I|N/A|N/A|N/A|N/A|N/A|
|987-654-321-000|20/01/2025|050|One-Time Taxpayer (Donor)|Garcia|Santos|Maria Elena|N/A|05/12/1992|Batangas City|13 V. Luna, Pinyahan, QC|F|M|0918-333-4444,|[m.santos@email.com](mailto:m.santos@email.com)|Rosa Garcia|Roberto Santos|Driver's License|N01-99-1234|01/09/2023|01/09/2033|N/A|N/A|N/A|I|N/A|N/A|N/A|N/A|N/A|
|||||||||||||||||||||||||||||||
|PARTIAL DEPENDENCIES||||||||||||||||||||||||||||||
|tin\_id ->|reg\_date|rdo\_code|taxpayer\_type|last\_name|first\_name|middle\_name|suffix|birth\_date|birth\_place|local\_address|gender|civil\_status|contact\_no|email|mother\_name|father\_name|spouse\_employment|spouse\_name|spouse\_tin|purpose|agent tin|agent\_rdo|agent\_address|agent\_contact\_no|agent\_email|||||
|||||||||||||||||||||||||||||||
|id\_number ->|id\_type|id\_effective|id\_expiry|||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|2NF||||||||||||||||||||||||||||||
|tin\_id ->|reg\_date|rdo\_code|taxpayer\_type|last\_name|first\_name|middle\_name|suffix|birth\_date|birth\_place|local\_address|gender|civil\_status|contact\_no|email|mother\_name|father\_name|spouse\_employment|spouse\_name|spouse\_tin|purpose|agent tin|agent\_rdo|agent\_address|agent\_contact\_no|agent\_email|||||
|||||||||||||||||||||||||||||||
|id\_number ->|id\_type|id\_effective|id\_expiry|||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|3NF||||||||||||||||||||||||||||||
|tin\_id|id\_number|last\_name|first\_name|middle\_name|suffix|birth\_date|birth\_place|local\_address|gender|civil\_status|contact\_no|email|mother\_name|father\_name|spouse\_tin|agent\_tin||||||||||||||
|||||||||||||||||||||||||||||||
|id\_number|id\_type|id\_effective|id\_expiry|tin\_id||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|spouse\_tin|spouse\_name|spouse\_employment|tin\_id|||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|agent\_tin|agent\_rdo|agent\_address|agent\_contact\_no|agent\_email||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|tin\_id|reg\_date|rdo\_code|taxpayer\_type|purpose||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|taxpayer information||||||||||||||||||||||||||||||
|tin\_id|id\_number|last\_name|first\_name|middle\_name|suffix|birth\_date|birth\_place|local\_address|gender|civil\_status|contact\_no|email|mother\_name|father\_name|spouse\_tin|agent\_tin||||||||||||||
|123-456-789-000|CRN-0111-2222333-4|Cruz|Bautista|Jose|Jr.|15/06/2025|Manila|45 Emerald Ave, Ortigas, Pasig|M|S|0917-111-2222|[j.cruz@email.com](mailto:j.cruz@email.com)|Elena Bautista|Jose Aliw Cruz Sr.|444-555-666-000|111-222-333-000||||||||||||||
|123-456-789-000|P1234123B|Cruz|Bautista|Jose|Jr.|15/06/2025|Manila|46 Emerald Ave, Ortigas, Pasig|M|S|0917-111-2222|[j.cruz@email.com](mailto:j.cruz@email.com)|Elena Bautista|Jose Aliw Cruz Sr.|444-555-666-001|111-222-333-001||||||||||||||
|987-654-321-000|P1234567B|Garcia|Santos|Maria Elena|N/A|05/12/1992|Batangas City|12 V. Luna, Pinyahan, QC|F|M|0918-333-4444,|[m.santos@email.com](mailto:m.santos@email.com)|Rosa Garcia|Roberto Santos|N/A|N/A||||||||||||||
|987-654-321-000|N01-99-1234|Garcia|Santos|Maria Elena|N/A|05/12/1992|Batangas City|13 V. Luna, Pinyahan, QC|F|M|0918-333-4444,|[m.santos@email.com](mailto:m.santos@email.com)|Rosa Garcia|Roberto Santos|N/A|N/A||||||||||||||
|||||||||||||||||||||||||||||||
|id information|||||||agent information|||||||||||||||||||||||
|id\_number|id\_type|id\_effective|id\_expiry|tin\_id|||agent\_tin|agent\_rdo|agent\_address|agent\_contact\_no|agent\_email|||||||||||||||||||
|CRN-0111-2222333-4|UMID|10/01/2020|10/01/2030|123-456-789-000|||111-222-333-000|043|789 Cubao, QC|0920-111-2222|tax.help@firm.ph|||||||||||||||||||
|P1234123B|Passport|25/12/2022|25/12/2032|123-456-789-000|||N/A|N/A|N/A|N/A|N/A|||||||||||||||||||
|P1234567B|Passport|15/05/2022|15/05/2032|987-654-321-000||||||||||||||||||||||||||
|N01-99-1234|Driver's License|01/09/2023|01/09/2033|987-654-321-000||||||||||||||||||||||||||
|||||||||||||||||||||||||||||||
|spouse information|||||||registration information|||||||||||||||||||||||
|spouse\_tin|spouse\_name|spouse\_employment|tin\_id||||tin\_id|reg\_date|rdo\_code|taxpayer\_type|purpose|||||||||||||||||||
|444-555-666-000|Maria Clara Dela Cruz|Employed|123-456-789-000||||123-456-789-000|20/01/2025|043|E.O. 98 (Non-Resident)|B|||||||||||||||||||
|N/A|N/A|N/A|987-654-321-000||||987-654-321-000|20/01/2025|050|One-Time Taxpayer (Donor)|I|||||||||||||||||||



