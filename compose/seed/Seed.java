import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Seed {

	private static final HttpClient HTTP = HttpClient.newHttpClient();

	private static final Pattern OBJECT = Pattern.compile("\\{[^{}]*\\}");

	private static final String BY = "sandbox-seed";

	private static final String REGULATORY = url("REGULATORY_API_URL", "http://localhost:8080");

	private static final String CONTROLS = url("CONTROL_API_URL", "http://localhost:8083");

	private static final String MAPPINGS = url("CONTROL_MAPPING_API_URL", "http://localhost:8084");

	private static int created;

	private static int found;

	record Item(String id, boolean isNew) {
	}

	public static void main(String[] args) throws Exception {
		Item hhs = authority("U.S. Department of Health and Human Services", "US");
		Item hipaa = framework(hhs, "HIPAA Security Rule", "HIPAA", "45 CFR Part 164, Subpart C");
		Item hipaaFile = file(hipaa, "HIPAA Security Rule, 45 CFR 164.302-318", "2013 consolidated",
				"2013-01-25", "https://www.ecfr.gov/current/title-45/subtitle-A/subchapter-C/part-164/subpart-C");
		Item admin = requirement(hipaaFile, null, "164.308", "Administrative safeguards", null, "APPROVED");
		Item securityManagement = requirement(hipaaFile, admin, "164.308(a)(1)(i)", "Security management process",
				"Implement policies and procedures to prevent, detect, contain, and correct security violations.",
				"APPROVED");
		Item workforce = requirement(hipaaFile, admin, "164.308(a)(3)(i)", "Workforce security",
				"Ensure that all members of the workforce have appropriate access to electronic protected health information.",
				"APPROVED");
		Item training = requirement(hipaaFile, admin, "164.308(a)(5)(i)", "Security awareness and training",
				"Implement a security awareness and training program for all members of the workforce.", "PENDING");
		requirement(hipaaFile, admin, "164.308(a)(7)(i)", "Contingency plan",
				"Establish policies and procedures for responding to an emergency that damages systems containing electronic protected health information.",
				"APPROVED");
		Item technical = requirement(hipaaFile, null, "164.312", "Technical safeguards", null, "APPROVED");
		Item accessControl = requirement(hipaaFile, technical, "164.312(a)(1)", "Access control",
				"Allow access only to those persons or software programs that have been granted access rights.",
				"APPROVED");
		Item auditControls = requirement(hipaaFile, technical, "164.312(b)", "Audit controls",
				"Implement mechanisms that record and examine activity in information systems that contain or use electronic protected health information.",
				"APPROVED");
		Item authentication = requirement(hipaaFile, technical, "164.312(d)", "Person or entity authentication",
				"Verify that a person or entity seeking access to electronic protected health information is the one claimed.",
				"PENDING");

		Item eu = authority("European Union", "EU");
		Item gdpr = framework(eu, "General Data Protection Regulation", "GDPR", "Regulation (EU) 2016/679");
		Item gdprFile = file(gdpr, "GDPR, Official Journal L 119", "OJ L 119, 4.5.2016", "2016-05-04",
				"https://eur-lex.europa.eu/eli/reg/2016/679/oj");
		Item article5 = requirement(gdprFile, null, "Art. 5", "Principles relating to processing of personal data",
				null, "APPROVED");
		Item integrity = requirement(gdprFile, article5, "Art. 5(1)(f)", "Integrity and confidentiality",
				"Personal data shall be processed in a manner that ensures appropriate security of the personal data.",
				"APPROVED");
		Item article25 = requirement(gdprFile, null, "Art. 25", "Data protection by design and by default",
				"Implement appropriate technical and organisational measures designed to implement data-protection principles.",
				"APPROVED");
		Item article32 = requirement(gdprFile, null, "Art. 32", "Security of processing", null, "APPROVED");
		Item encryption = requirement(gdprFile, article32, "Art. 32(1)(a)", "Pseudonymisation and encryption",
				"The pseudonymisation and encryption of personal data.", "PENDING");
		requirement(gdprFile, article32, "Art. 32(1)(b)", "Confidentiality, integrity, availability and resilience",
				"The ability to ensure the ongoing confidentiality, integrity, availability and resilience of processing systems and services.",
				"PENDING");
		requirement(gdprFile, article32, "Art. 32(1)(d)", "Regular testing",
				"A process for regularly testing, assessing and evaluating the effectiveness of technical and organisational measures.",
				"APPROVED");

		Item fca = authority("Financial Conduct Authority", "UK");
		framework(fca, "Senior Management Arrangements, Systems and Controls", "SYSC", "FCA Handbook, SYSC");

		Item ac = group("AC", "Access Control");
		Item at = group("AT", "Awareness and Training");
		Item au = group("AU", "Audit and Accountability");
		Item ia = group("IA", "Identification and Authentication");
		Item ra = group("RA", "Risk Assessment");
		Item sc = group("SC", "System and Communications Protection");
		Item ac2 = control(ac, null, "AC-2", "Account Management",
				"Define, create, enable, modify, review, disable, and remove system accounts.", "APPROVED");
		control(ac, ac2, "AC-2(1)", "Automated System Account Management",
				"Support the management of system accounts using automated mechanisms.", "APPROVED");
		Item ac3 = control(ac, null, "AC-3", "Access Enforcement",
				"Enforce approved authorizations for logical access to information and system resources.", "APPROVED");
		Item at2 = control(at, null, "AT-2", "Literacy Training and Awareness",
				"Provide security and privacy literacy training to system users.", "PENDING");
		Item au2 = control(au, null, "AU-2", "Event Logging",
				"Identify the types of events that the system is capable of logging.", "APPROVED");
		Item au6 = control(au, null, "AU-6", "Audit Record Review, Analysis, and Reporting",
				"Review and analyze system audit records for indications of inappropriate or unusual activity.",
				"APPROVED");
		Item ia2 = control(ia, null, "IA-2", "Identification and Authentication (Organizational Users)",
				"Uniquely identify and authenticate organizational users.", "APPROVED");
		Item ra3 = control(ra, null, "RA-3", "Risk Assessment",
				"Conduct a risk assessment of the system and the information it processes, stores, or transmits.",
				"APPROVED");
		Item sc8 = control(sc, null, "SC-8", "Transmission Confidentiality and Integrity",
				"Protect the confidentiality and integrity of transmitted information.", "APPROVED");
		Item sc13 = control(sc, null, "SC-13", "Cryptographic Protection",
				"Implement the types of cryptography required for each specified cryptographic use.", "PENDING");
		Item sc28 = control(sc, null, "SC-28", "Protection of Information at Rest",
				"Protect the confidentiality and integrity of information at rest.", "APPROVED");
		Item sc12 = control(sc, null, "SC-12", "Cryptographic Key Establishment and Management",
				"Establish and manage cryptographic keys when cryptography is employed within the system.", "PENDING");
		reject(CONTROLS + "/controls/", sc12, "Covered by SC-13 for this catalog.");

		mapping(securityManagement, ra3, "A risk analysis is the first step of the security management process.",
				"APPROVED");
		mapping(workforce, ac2, "Workforce access is granted and removed through account management.", "APPROVED");
		mapping(training, at2, "Security awareness training for the workforce.", "PENDING");
		mapping(accessControl, ac3, "Access rights are enforced by the system.", "APPROVED");
		mapping(auditControls, au2, "Activity is recorded by event logging.", "APPROVED");
		mapping(auditControls, au6, "Recorded activity is examined.", "PENDING");
		mapping(authentication, ia2, "Users are verified before they get access.", "PENDING");
		mapping(integrity, sc8, "Security of personal data in transit.", "APPROVED");
		mapping(encryption, sc28, "Encryption of personal data at rest.", "PENDING");
		mapping(encryption, sc13, "Cryptography used for encryption.", "PENDING");
		Item byDesign = mapping(article25, ac3, "Access enforcement as a design measure.", "PENDING");
		reject(MAPPINGS + "/control-mappings/", byDesign, "Too narrow for data protection by design.");

		System.out.println("Sandbox seed: " + created + " created, " + found + " already present");
	}

	private static Item authority(String name, String jurisdiction) throws Exception {
		return ensure(REGULATORY + "/authorities", REGULATORY + "/authorities", List.of("name", name),
				json("name", name, "jurisdiction", jurisdiction, "createdBy", BY));
	}

	private static Item framework(Item authority, String name, String shortName, String citation) throws Exception {
		return ensure(REGULATORY + "/frameworks?authorityId=" + authority.id(), REGULATORY + "/frameworks",
				List.of("name", name), json("authorityId", authority.id(), "name", name, "shortName", shortName,
						"citation", citation, "createdBy", BY));
	}

	private static Item file(Item framework, String title, String versionLabel, String publicationDate,
			String sourceUrl) throws Exception {
		return ensure(REGULATORY + "/files?frameworkId=" + framework.id(), REGULATORY + "/files",
				List.of("title", title), json("frameworkId", framework.id(), "title", title, "sourceUrl", sourceUrl,
						"versionLabel", versionLabel, "publicationDate", publicationDate, "createdBy", BY));
	}

	private static Item requirement(Item file, Item parent, String provisionRef, String heading, String text,
			String status) throws Exception {
		return ensure(REGULATORY + "/requirements?fileId=" + file.id(), REGULATORY + "/requirements",
				List.of("provisionRef", provisionRef),
				json("fileId", file.id(), "parentRequirementId", parent == null ? null : parent.id(), "provisionRef",
						provisionRef, "heading", heading, "text", text, "status", status, "createdBy", BY));
	}

	private static Item group(String groupRef, String title) throws Exception {
		return ensure(CONTROLS + "/control-groups", CONTROLS + "/control-groups", List.of("groupRef", groupRef),
				json("groupRef", groupRef, "title", title, "createdBy", BY));
	}

	private static Item control(Item group, Item parent, String controlRef, String title, String statement,
			String status) throws Exception {
		return ensure(CONTROLS + "/controls", CONTROLS + "/controls", List.of("controlRef", controlRef),
				json("groupId", group.id(), "parentControlId", parent == null ? null : parent.id(), "controlRef",
						controlRef, "title", title, "statement", statement, "status", status, "createdBy", BY));
	}

	private static Item mapping(Item requirement, Item control, String rationale, String status) throws Exception {
		return ensure(MAPPINGS + "/control-mappings?requirementId=" + requirement.id() + "&controlId=" + control.id(),
				MAPPINGS + "/control-mappings", List.of("requirementId", requirement.id(), "controlId", control.id()),
				json("requirementId", requirement.id(), "controlId", control.id(), "rationale", rationale, "status",
						status, "createdBy", BY));
	}

	private static void reject(String resourceUrl, Item item, String comment) throws Exception {
		if (item.isNew()) {
			send(HttpRequest.newBuilder(URI.create(resourceUrl + item.id() + "/review"))
				.header("Content-Type", "application/json")
				.PUT(HttpRequest.BodyPublishers
					.ofString(json("status", "REJECTED", "reviewedBy", BY, "comment", comment))), 200);
		}
	}

	private static Item ensure(String listUrl, String createUrl, List<String> match, String body) throws Exception {
		String list = send(HttpRequest.newBuilder(URI.create(listUrl)).GET(), 200).body();
		Optional<String> existing = OBJECT.matcher(list)
			.results()
			.map(MatchResult::group)
			.filter(object -> matches(object, match))
			.findFirst();
		if (existing.isPresent()) {
			found++;
			return new Item(field(existing.get(), "id"), false);
		}
		HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(createUrl))
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body)), 201);
		String location = response.headers().firstValue("Location").orElseThrow();
		created++;
		return new Item(location.substring(location.lastIndexOf('/') + 1), true);
	}

	private static boolean matches(String object, List<String> match) {
		for (int i = 0; i < match.size(); i += 2) {
			if (!match.get(i + 1).equals(field(object, match.get(i)))) {
				return false;
			}
		}
		return true;
	}

	private static HttpResponse<String> send(HttpRequest.Builder request, int expected) throws Exception {
		HttpRequest built = request.build();
		HttpResponse<String> response = HTTP.send(built, HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != expected) {
			throw new IllegalStateException(built.method() + " " + built.uri() + " returned "
					+ response.statusCode() + ": " + response.body());
		}
		return response;
	}

	private static String field(String object, String key) {
		Matcher value = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(null|\"((?:[^\"\\\\]|\\\\.)*)\")")
			.matcher(object);
		if (!value.find() || value.group(2) == null) {
			return null;
		}
		return value.group(2).replace("\\\"", "\"").replace("\\\\", "\\");
	}

	private static String json(String... pairs) {
		List<String> fields = new ArrayList<>();
		for (int i = 0; i < pairs.length; i += 2) {
			String value = pairs[i + 1];
			fields.add("\"" + pairs[i] + "\":" + (value == null ? "null"
					: "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""));
		}
		return "{" + String.join(",", fields) + "}";
	}

	private static String url(String variable, String fallback) {
		return System.getenv().getOrDefault(variable, fallback) + "/api/v1";
	}

}
