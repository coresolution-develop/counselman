package com.coresolution.csm.controller;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.text.SimpleDateFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Comparator;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.http.HttpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import com.coresolution.csm.config.SsoReturn;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.core.io.InputStreamResource;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import com.coresolution.csm.config.InstDetails;
import com.coresolution.csm.serivce.CounselListService;
import com.coresolution.csm.serivce.CsmAuthService;
import com.coresolution.csm.serivce.CsmSchemaBootstrapService;
import com.coresolution.csm.serivce.PlatformPriceCache;
import com.coresolution.csm.web.PriceSourcePresenter;
import com.coresolution.csm.util.JeonFormat;
import com.coresolution.csm.serivce.PermissionResolver;
import com.coresolution.csm.serivce.RoomBoardService;
import org.springframework.jdbc.core.JdbcTemplate;
import com.coresolution.csm.serivce.CsmEmailService;
import com.coresolution.csm.serivce.ModuleFeatureService;
import com.coresolution.csm.serivce.CsmPasswordResetTokenService;
import com.coresolution.csm.serivce.CsmSmsOtpService;
import com.coresolution.csm.serivce.ExternalSmsGatewayService;
import com.coresolution.csm.util.AuthContactValidator;
import com.coresolution.csm.util.SmsRefkey;
import com.coresolution.csm.serivce.SmsService;
import com.coresolution.csm.util.AES128;
import com.coresolution.csm.vo.AdmissionReservationItem;
import com.coresolution.csm.vo.Card;
import com.coresolution.csm.vo.Category1;
import com.coresolution.csm.vo.Category2;
import com.coresolution.csm.vo.Category1WithSubcategoriesAndOptions;
import com.coresolution.csm.vo.Category2WithOptions;
import com.coresolution.csm.vo.Category3;
import com.coresolution.csm.vo.CounselData;
import com.coresolution.csm.vo.CounselDataEntry;
import com.coresolution.csm.vo.CounselLog;
import com.coresolution.csm.vo.CounselLogGuardian;
import com.coresolution.csm.vo.CounselReservation;
import com.coresolution.csm.vo.Counsel_phone;
import com.coresolution.csm.vo.Criteria;
import com.coresolution.csm.vo.Guardian;
import com.coresolution.csm.vo.Instdata;
import com.coresolution.csm.vo.OrderedItem;
import com.coresolution.csm.vo.Paging;
import com.coresolution.csm.vo.SmsTemplate;
import com.coresolution.csm.vo.Userdata;
import com.coresolution.csm.vo.UserdataCs;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import jakarta.annotation.Nullable;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;

@Slf4j
@Validated
@Controller
@RequestMapping("/")
public class PageController {
    @Autowired
    private CsmAuthService cs;

    @Value("${mediplat.platform.base-url:http://localhost:8082}")
    private String mediplatPlatformBaseUrl;
    /** Logout return for users who came through SSO from another platform (see SsoReturn) */
    @Value("${csm.sso.return-allow:}")
    private String ssoReturnAllow;

    @Value("${csm.base-url:}")
    private String csmBaseUrl;
    @Autowired
    private CsmPasswordResetTokenService tokenService;
    @Autowired
    private CsmSmsOtpService smsOtpService;
    @Autowired
    private CsmEmailService emailService;
    @Autowired
    private SmsService ss;

    /**
     * 단가 수신 상태 표시용 (CSM-2).
     *
     * <p>{@code required = false} — CSM-3 미배포·미설정에서는 빈이 없다.
     * 그때 화면은 전 기관 "수신 이력 없음" 으로 나온다. 기능이 꺼진 상태를
     * 화면이 그대로 말하는 것이라 맞다.
     */
    @Autowired(required = false)
    private PlatformPriceCache platformPriceCache;

    /**
     * 단가 수신이 낡았다고 판정하는 기준(분).
     *
     * <p>플랫폼 PLAT-1 의 {@code PRICE_POLL_STALE_MINUTES} 와 <b>같은 값</b>을 쓴다.
     * 근거는 {@link PriceSourcePresenter} 클래스 주석에 있다.
     */
    @Value("${csm.sms.price.stale-minutes:15}")
    private int priceStaleMinutes;

    @Autowired
    private ExternalSmsGatewayService externalSmsGatewayService;
    @Autowired
    private com.coresolution.csm.serivce.SmsBatchService smsBatchService;
    @Autowired
    private CounselListService counselListService;
    @Autowired
    private ModuleFeatureService moduleFeatureService;
    @Autowired
    private RoomBoardService roomBoardService;
    @Autowired
    private com.coresolution.csm.serivce.ChatTokenService chatTokenService;
    @Autowired
    private PlatformTransactionManager transactionManager;
    private TransactionTemplate transactionTemplate;

    @PostConstruct
    void initTransactionTemplate() {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }
    @Value("${app.counsel.audio.base-dir:${user.home}/csm-audio}")
    private String counselAudioBaseDir;
    @Value("${app.counsel.file.base-dir:${user.home}/csm-counsel-files}")
    private String counselFileBaseDir;
    @Value("${ncp.clova.invoke-url:}")
    private String clovaInvokeUrl;
    @Value("${ncp.clova.secret-key:}")
    private String clovaSecretKey;
    @Value("${ncp.clova.grpc-url:}")
    private String clovaGrpcUrl;
    @Value("${openai.api.base-url:https://api.openai.com/v1}")
    private String openAiBaseUrl;
    @Value("${openai.api.key:}")
    private String openAiApiKey;
    @Value("${openai.api.model:gpt-4.1-mini}")
    private String openAiModel;
    @Value("${app.counsel.list.hidden-columns:cs_idx,cs_col_01_hash}")
    private String counselListHiddenColumnsRaw;
    private static final String DEFAULT_ADMISSION_PLEDGE_TEXT = "본인은 입원 연계 및 상담을 위해 제공한 정보가 병원 입원 진행에 활용되는 것에 동의합니다. "
            + "또한 상담 과정에서 안내받은 내용을 확인하였으며, 안내된 절차에 따라 성실히 협조할 것을 서약합니다.";
    static final String DEFAULT_PLEDGE_TEMPLATE_CONTENT =
            "<h1 style=\"text-align:center;font-size:22pt;padding:24px 0 14px;\">입원서약서</h1>"
            + "<p><strong>※ 환자의 인적사항</strong></p>"
            + "<table style=\"width:966px;border-collapse:collapse;margin:0 auto 16px;border:1px solid #b0b0b0;\">"
            + "<colgroup><col style=\"width:120px;\"><col style=\"width:363px;\"><col style=\"width:120px;\"><col style=\"width:363px;\"></colgroup>"
            + "<tbody><tr>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;background:#f5f5f5;font-weight:500;text-align:center;\">성명</td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;\"><span data-field-key=\"patient_name\" data-label=\"환자명\" class=\"tiptap-field-chip\" contenteditable=\"false\">{{환자명}}</span></td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;background:#f5f5f5;font-weight:500;text-align:center;\">차트번호</td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;\"><span data-field-key=\"chart_no\" data-label=\"차트번호\" class=\"tiptap-field-chip\" contenteditable=\"false\">{{차트번호}}</span></td>"
            + "</tr><tr>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;background:#f5f5f5;font-weight:500;text-align:center;\">입원병실</td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;\"><span data-field-key=\"room\" data-label=\"병실\" class=\"tiptap-field-chip\" contenteditable=\"false\">{{병실}}</span></td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;background:#f5f5f5;font-weight:500;text-align:center;\">성별</td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;\">◉ 남 &nbsp;&nbsp;&nbsp; ◉ 여</td>"
            + "</tr><tr>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;background:#f5f5f5;font-weight:500;text-align:center;\">생년월일</td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;\"><span data-field-key=\"patient_birth\" data-label=\"생년월일\" class=\"tiptap-field-chip\" contenteditable=\"false\">{{생년월일}}</span></td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;background:#f5f5f5;font-weight:500;text-align:center;\">전화</td>"
            + "<td style=\"border:1px solid #b0b0b0;padding:8px 12px;\"><span data-field-key=\"patient_phone\" data-label=\"환자 연락처\" class=\"tiptap-field-chip\" contenteditable=\"false\">{{환자 연락처}}</span></td>"
            + "</tr></tbody></table>"
            + "<p>&nbsp;본인(환자의 주보호자)은 귀 의료기관에서 제시한 제반 규칙을 준수함은 물론, 치료와 퇴원 등 의사 및 간호사(또는 직원)의 정당한 지시에 따르며, 아래의 내용을 읽고 서약 및 동의합니다.</p>"
            + "<p><span style=\"color: rgb(248, 123, 12);\">1. 입원 기간 중 예기치 않은 사고(골절, 타박상, 개방성 상처 등)나 응급상황 시 본원에서 치료할 수 없는 상태이거나 의료진 판단으로 응급처치 가능한 병원으로 전원을 요구할 수 있으며 또한 환자 및 보호자가 원할 경우 담당의사와 상의 후 타 병원으로 전원 할 수 있습니다.</span></p>"
            + "<p><span style=\"color: rgb(248, 123, 12);\">2. 노인은 골다공증, 피부의 약화로 쉽게 골절 또는 멍이 들 수 있으므로 의료기관의 정당한 진료지침이나 교육에 반하는 무단 외출·외박 등으로 인하여 발생하는 환자의 손해에 대한 책임은 원칙적으로 모두 환자에게 있습니다.</span></p>"
            + "<p>3. 진료 상 발생하는 모든 문제에 대하여 분쟁이 생겼을 때에는 『의료사고 피해구제 및 의료분쟁 조정 등에 관한 법률』에 의한 한국 의료분쟁조정중재원에 그 조정을 신청할 수 있음에 동의합니다.</p>"
            + "<p><br></p>"
            + "<p><strong><span style=\"font-size: 1.2em; color: rgb(48, 48, 48);\">※ 환자본인, 주보호자 및 부보호자에 대한 안내</span></strong></p>"
            + "<p>1. 주보호자는 환자의 입원과 전원, 퇴원 등의 절차상 동의인 이며, 환자 상태의 급격한 변화, 낙상 등의 안전사고, 사망 등 환자입원생활에 관련된 사항에 대해 <strong>일차적 연락대상</strong>이며 타보호자는 <strong>상담이 제한</strong>됩니다. 주보호자 변경 시에는 주보호자변경요청서를 통해서만 가능합니다.</p>"
            + "<p>2. 주보호자 및 부보호자는 환자의 입원비용과 기타 제반 비용 발생 시 매월 <strong>정산의 책임</strong>을 지게 되며(보증채무최고액:30,000,000원 보증기간:3년), 2개월 미납시 본원은 퇴원권유 할 수 있습니다.</p>"
            + "<p>3. 주보호자는 환자의 입원기록 외 사본 발급 및 제증명 발급의 주체가 되며, 수혈동의서, 신체 보호대 동의서, 심폐소생술거부동의서, 낙상관련설명안내서, 병원비 등의 규정상 동의절차가 필요한 경우 <strong>서명 대상자</strong>가 됩니다.</p>"
            + "<p>4. 입원생활에 관련 법적 분쟁 발생 시 원칙적으로 환자 본인이 의료기관의 소송 상대방이 되며, 불가피할 경우 주보호자가 <strong>법적 대리인</strong>이 됩니다.</p>"
            + "<p><br></p>"
            + "<div class=\"ap-guardian-section\">"
            + "<div style=\"font-size:15pt;font-weight:bold;color:#303030;width:966px;margin:0 auto 4px;\">※ 주보호자</div>"
            + "<table style=\"width:966px;border-collapse:collapse;margin:0 auto 20px;border:1px solid #c7c7c7;\">"
            + "<colgroup><col style=\"width:65px;\"><col style=\"width:100px;\"><col style=\"width:300px;\"><col style=\"width:420px;\"><col style=\"width:81px;\"></colgroup>"
            + "<tbody>"
            + "<tr style=\"height:56px;\">"
            + "<td rowspan=\"3\" style=\"width:65px;text-align:center;background-color:#fafafa;border:1px solid #c7c7c7;\">주<br>보<br>호<br>자</td>"
            + "<td style=\"border:1px solid #dadada;\">성 명</td>"
            + "<td style=\"text-align:left;border:1px solid #dadada;\"><span data-field-key=\"guardian_name\" data-field-label=\"주보호자 성명\" class=\"tiptap-field-chip\">{{주보호자 성명}}</span></td>"
            + "<td style=\"border:1px solid #dadada;\">(관계 : <span data-field-key=\"guardian_relation\" data-field-label=\"주보호자 관계\" class=\"tiptap-field-chip\">{{주보호자 관계}}</span>)</td>"
            + "<td style=\"text-align:center;border:1px solid #dadada;\">(서&nbsp;&nbsp;&nbsp;명)</td>"
            + "</tr>"
            + "<tr style=\"height:56px;\">"
            + "<td style=\"border:1px solid #dadada;\">주 소</td>"
            + "<td colspan=\"3\" style=\"text-align:left;border:1px solid #dadada;\"><span data-field-key=\"guardian_addr\" data-field-label=\"주보호자 주소\" class=\"tiptap-field-chip\">{{주보호자 주소}}</span></td>"
            + "</tr>"
            + "<tr style=\"height:56px;\">"
            + "<td style=\"border:1px solid #dadada;\">휴대폰 번호</td>"
            + "<td style=\"text-align:left;border:1px solid #dadada;\"><span data-field-key=\"guardian_phone\" data-field-label=\"주보호자 연락처\" class=\"tiptap-field-chip\">{{주보호자 연락처}}</span></td>"
            + "<td colspan=\"2\" style=\"border:1px solid #dadada;text-align:right;\">☐ 비용안내</td>"
            + "</tr>"
            + "</tbody></table>"
            + "</div>"
            + "<div class=\"ap-guardian-section\">"
            + "<div style=\"font-size:15pt;font-weight:bold;color:#303030;width:966px;margin:0 auto 4px;\">※ 부보호자</div>"
            + "<table style=\"width:966px;border-collapse:collapse;margin:0 auto 20px;border:1px solid #c7c7c7;\">"
            + "<colgroup><col style=\"width:65px;\"><col style=\"width:100px;\"><col style=\"width:300px;\"><col style=\"width:420px;\"><col style=\"width:81px;\"></colgroup>"
            + "<tbody>"
            + "<tr style=\"height:56px;\">"
            + "<td rowspan=\"3\" style=\"width:65px;text-align:center;background-color:#fafafa;border:1px solid #c7c7c7;\">부<br>보<br>호<br>자</td>"
            + "<td style=\"border:1px solid #dadada;\">성 명</td>"
            + "<td style=\"text-align:left;border:1px solid #dadada;\"><span data-field-key=\"sub_guardian_name\" data-field-label=\"부보호자 성명\" class=\"tiptap-field-chip\">{{부보호자 성명}}</span></td>"
            + "<td style=\"border:1px solid #dadada;\">(관계 : <span data-field-key=\"sub_guardian_relation\" data-field-label=\"부보호자 관계\" class=\"tiptap-field-chip\">{{부보호자 관계}}</span>)</td>"
            + "<td style=\"text-align:center;border:1px solid #dadada;\">(서&nbsp;&nbsp;&nbsp;명)</td>"
            + "</tr>"
            + "<tr style=\"height:56px;\">"
            + "<td style=\"border:1px solid #dadada;\">주 소</td>"
            + "<td colspan=\"3\" style=\"text-align:left;border:1px solid #dadada;\"><span data-field-key=\"sub_guardian_addr\" data-field-label=\"부보호자 주소\" class=\"tiptap-field-chip\">{{부보호자 주소}}</span></td>"
            + "</tr>"
            + "<tr style=\"height:56px;\">"
            + "<td style=\"border:1px solid #dadada;\">휴대폰 번호</td>"
            + "<td style=\"text-align:left;border:1px solid #dadada;\"><span data-field-key=\"sub_guardian_phone\" data-field-label=\"부보호자 연락처\" class=\"tiptap-field-chip\">{{부보호자 연락처}}</span></td>"
            + "<td colspan=\"2\" style=\"border:1px solid #dadada;text-align:right;\">☐ 비용안내</td>"
            + "</tr>"
            + "</tbody></table>"
            + "</div>"
            + "<div class=\"ap-consent-section\">"
            + "<table style=\"width:966px;border-collapse:collapse;margin:0 auto 16px;border:1px solid #c7c7c7;\">"
            + "<tbody>"
            + "<tr><td style=\"background-color:#fafafa;border:1px solid #c7c7c7;padding:8px 12px;font-weight:bold;\">동의사유</td></tr>"
            + "<tr><td style=\"border:1px solid #c7c7c7;padding:10px 16px;\">"
            + "☐ 본인이 원함 &nbsp;&nbsp; ☐ 가족 및 보호자가 원함 &nbsp;&nbsp; ☐ 치료에 필요함 &nbsp;&nbsp; ☐ 기타"
            + "</td></tr>"
            + "</tbody></table>"
            + "</div>"
            + "<div class=\"ap-vip-section\">"
            + "<table style=\"width:966px;border-collapse:collapse;margin:0 auto 16px;border:1px solid #c7c7c7;\">"
            + "<tbody>"
            + "<tr><td style=\"background-color:#fafafa;border:1px solid #c7c7c7;padding:8px 12px;font-weight:bold;\">상급병실 사용 동의</td></tr>"
            + "<tr><td style=\"border:1px solid #c7c7c7;padding:10px 16px;\">"
            + "☐ 동의함 &nbsp;&nbsp; ☐ 동의하지 않음"
            + "</td></tr>"
            + "</tbody></table>"
            + "</div>"
            + "<div class=\"ap-signer-section\" style=\"text-align:right;padding:12px 0;color:#222;font-size:14pt;width:966px;margin:0 auto;display:flex;justify-content:flex-end;align-items:center;\">"
            + "신청인 &nbsp;( 관계 :&nbsp;"
            + "<span class=\"tiptap-field-chip\" data-field-key=\"signer_relation\" data-field-label=\"관계\" contenteditable=\"false\">관계</span>"
            + "&nbsp;) :&nbsp;"
            + "<span class=\"tiptap-field-chip\" data-field-key=\"signer_name\" data-field-label=\"성명\" contenteditable=\"false\">성명</span>"
            + "&emsp;&emsp;&emsp;&emsp;&emsp;&emsp;( 서&emsp;명 )"
            + "</div>"
            + "<div class=\"ap-signer-section\" style=\"font-size:12pt;color:#555;padding-bottom:16px;width:966px;margin:0 auto;\">"
            + "서명일시: <span id=\"ap_signed_at_view\"></span>"
            + "</div>";
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().build();
    @Autowired
    private PermissionResolver permissionResolver;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private AES128 aes;
    @Value("${login.aes-key}")
    private String aesKey;

    @RequestMapping("login")
    public String login() {
        return "redirect:" + resolveMediplatLoginRedirectUrl();
    }

    @GetMapping({ "findpwd", "/findpwd" })
    public String findpwd() {
        return "csm/login/Findpwd";
    }

    @PostMapping({ "findpwd/post", "/findpwd/post" })
    @ResponseBody
    public Map<String, Object> postFindpwd(
            @RequestParam("us_col_04") @NotBlank @Size(max = 100) String usCol04,
            @RequestParam("us_col_02") @NotBlank @Size(max = 50) String usCol02,
            @RequestParam("us_col_12") @NotBlank @Size(max = 100) String usCol12,
            @RequestParam(value = "channel", required = false, defaultValue = "email") String channel,
            HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String resolvedInst = cs.resolveInst(usCol04);
            if (resolvedInst == null || resolvedInst.isBlank()) {
                response.put("result", false);
                response.put("msg", "기관 정보가 존재하지 않습니다. 기관코드 또는 기관명을 확인해 주세요.");
                return response;
            }
            usCol04 = resolvedInst;
            response.put("resolvedInst", resolvedInst);

            boolean exists = cs.findUserByIdAndName(usCol02, usCol12, usCol04);
            if (!exists) {
                response.put("result", false);
                response.put("msg", "사용자 정보가 존재하지 않습니다.");
                return response;
            }

            Userdata user = cs.userInfoById(usCol04, usCol02);
            if (user == null) {
                response.put("result", false);
                response.put("msg", "사용자 정보를 불러올 수 없습니다.");
                return response;
            }

            if ("sms".equalsIgnoreCase(channel)) {
                return sendOtpBySms(user, usCol04, response);
            }

            String rawEmail = user.getUs_col_11();
            if (rawEmail == null || rawEmail.trim().isEmpty()) {
                response.put("result", false);
                response.put("msg", "등록된 이메일이 없습니다. 관리자에게 비밀번호 초기화를 요청해 주세요.");
                return response;
            }
            if (!AuthContactValidator.isValidEmail(rawEmail)) {
                log.warn("[findpwd/email] invalid stored email format inst={} userId={}", usCol04, usCol02);
                response.put("result", false);
                response.put("msg", "등록된 이메일 형식이 올바르지 않습니다. 관리자에게 비밀번호 초기화를 요청해 주세요.");
                return response;
            }
            String email = rawEmail.trim();

            String token = tokenService.generateToken(email, usCol04, String.valueOf(user.getUs_col_01()));
            String resetLink = buildResetLink(request, String.valueOf(user.getUs_col_01()), usCol04, token);
            String instName = Optional.ofNullable(cs.coreInstFindByCode(usCol04))
                    .map(Instdata::getId_col_02)
                    .orElse("");
            emailService.sendPasswordResetLink(
                    email,
                    resetLink,
                    String.valueOf(user.getUs_col_01()),
                    usCol04,
                    usCol02,
                    instName);

            String emailMask = AuthContactValidator.maskEmail(email);
            response.put("result", true);
            response.put("emailMask", emailMask);
            response.put("msg", "등록된 이메일 " + emailMask + "(으)로 비밀번호 변경 링크를 전송하였습니다.");
            return response;
        } catch (Exception e) {
            log.error("[findpwd/post] fail inst={}, userId={}", usCol04, usCol02, e);
            response.put("result", false);
            response.put("msg", "비밀번호 변경 요청 중 오류가 발생했습니다.");
            return response;
        }
    }

    private Map<String, Object> sendOtpBySms(Userdata user, String inst, Map<String, Object> response) {
        String phone = user.getUs_col_10();
        if (phone == null || phone.trim().isEmpty()) {
            response.put("result", false);
            response.put("msg", "등록된 휴대폰 번호가 없습니다. 관리자에게 비밀번호 초기화를 요청해 주세요.");
            return response;
        }
        String normalizedPhone = AuthContactValidator.normalizePhone(phone);
        if (!AuthContactValidator.isValidKrMobile(normalizedPhone)) {
            log.warn("[findpwd/sms] invalid stored phone format inst={} userId={}", inst, user.getUs_col_01());
            response.put("result", false);
            response.put("msg", "등록된 휴대폰 번호 형식이 올바르지 않습니다. 관리자에게 비밀번호 초기화를 요청해 주세요.");
            return response;
        }

        String from = resolveOtpSenderNumber(inst);
        if (from == null) {
            response.put("result", false);
            response.put("msg", "발신번호가 등록되어 있지 않습니다. 관리자에게 문의해 주세요.");
            return response;
        }

        String userIdStr = String.valueOf(user.getUs_col_01());
        String code = smsOtpService.issue(inst, userIdStr, user.getUs_col_11(), normalizedPhone);
        String message = "[CSM] 비밀번호 변경 인증번호: " + code + " (5분 이내 입력)";
        // 이력에는 인증번호 평문을 남기지 않는다.
        String historyContents = "[CSM] 비밀번호 변경 인증번호: ****** (5분 이내 입력)";

        try {
            // OTP 는 과금 제외(billable='N')이며 cost 도 0 으로 기록한다 — 차감 합산에서 billable
            // 조건이 누락되어도 기관에 청구될 수 없게 구조적으로 막는다. 회사 부담분 비용이
            // 필요하면 조회 시점에 COUNT × 단가로 계산한다 (docs/sms-batch-ops.md).
            // refkey 는 MP-{inst}-{historyId} 를 따르므로 결과 리포트 콜백 매핑도 정상 동작한다.
            String fromDigits = from.replaceAll("[^0-9]", "");
            com.coresolution.csm.serivce.SmsBatchService.RecipientResult sendResult =
                    smsBatchService.sendOne(inst, message, historyContents, fromDigits, normalizedPhone,
                            "sms", null, 0, "N", null);
            if (!"SUCCESS".equals(sendResult.status())) {
                log.warn("[findpwd/sms] send not accepted inst={} userId={} status={} reason={}",
                        inst, userIdStr, sendResult.status(), sendResult.reason());
                smsOtpService.consume(inst, userIdStr);
                response.put("result", false);
                response.put("msg", "SMS 발송에 실패했습니다. 잠시 후 다시 시도해 주세요.");
                return response;
            }
        } catch (Exception e) {
            log.error("[findpwd/sms] send fail inst={} userId={}", inst, userIdStr, e);
            smsOtpService.consume(inst, userIdStr);
            response.put("result", false);
            response.put("msg", "SMS 발송 중 오류가 발생했습니다.");
            return response;
        }

        response.put("result", true);
        response.put("requireOtp", true);
        response.put("phoneMask", AuthContactValidator.maskKrMobile(normalizedPhone));
        response.put("msg", "인증번호를 전송했습니다.");
        return response;
    }

    /**
     * 비밀번호 재설정 절대 URL 생성.
     * 우선순위: csm.base-url 설정값 → request 헤더 폴백.
     * 설정값이 없을 때만 request에 의존하므로 Host Header Injection 위험을 최소화한다.
     */
    String buildResetLink(HttpServletRequest request, String userIdx, String inst, String token) {
        String base = resolveCsmBaseUrl(request);
        return base
                + "/ResetPwd?us_col_01=" + userIdx
                + "&inst=" + inst
                + "&token=" + token;
    }

    String resolveCsmBaseUrl(HttpServletRequest request) {
        if (StringUtils.hasText(csmBaseUrl)) {
            String trimmed = csmBaseUrl.trim();
            while (trimmed.endsWith("/")) {
                trimmed = trimmed.substring(0, trimmed.length() - 1);
            }
            return trimmed;
        }
        if (request == null) return "";
        StringBuilder sb = new StringBuilder()
                .append(request.getScheme()).append("://").append(request.getServerName());
        int port = request.getServerPort();
        if (port != 80 && port != 443) sb.append(':').append(port);
        sb.append(request.getContextPath());
        return sb.toString();
    }

    private String resolveOtpSenderNumber(String inst) {
        try {
            String safe = cs.sanitizeInstPublic(inst);
            List<String> rows = jdbcTemplate.queryForList(
                    "SELECT phone_num FROM csm.phone_number_" + safe + " ORDER BY id ASC LIMIT 1",
                    String.class);
            if (rows.isEmpty()) return null;
            String num = rows.get(0);
            return num == null ? null : num.replaceAll("[^0-9]", "");
        } catch (Exception e) {
            log.warn("[findpwd/sms] sender lookup failed inst={}: {}", inst, e.getMessage());
            return null;
        }
    }

    @PostMapping({ "findpwd/verify-otp", "/findpwd/verify-otp" })
    @ResponseBody
    public Map<String, Object> verifyOtp(
            @RequestParam("us_col_04") @NotBlank @Size(max = 100) String usCol04,
            @RequestParam("us_col_02") @NotBlank @Size(max = 50) String usCol02,
            @RequestParam("code") @NotBlank @Size(max = 10) String code,
            HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String resolvedInst = cs.resolveInst(usCol04);
            if (resolvedInst == null || resolvedInst.isBlank()) {
                response.put("result", false);
                response.put("msg", "기관 정보가 존재하지 않습니다.");
                return response;
            }
            usCol04 = resolvedInst;

            Userdata user = cs.userInfoById(usCol04, usCol02);
            if (user == null) {
                response.put("result", false);
                response.put("msg", "사용자 정보를 불러올 수 없습니다.");
                return response;
            }

            String userIdStr = String.valueOf(user.getUs_col_01());
            CsmSmsOtpService.VerifyResult vr = smsOtpService.verify(usCol04, userIdStr, code);
            switch (vr) {
                case OK:
                    break;
                case EXPIRED:
                    response.put("result", false);
                    response.put("msg", "인증번호가 만료되었습니다. 다시 요청해 주세요.");
                    return response;
                case TOO_MANY_ATTEMPTS:
                    response.put("result", false);
                    response.put("msg", "인증 시도 횟수를 초과했습니다. 처음부터 다시 시도해 주세요.");
                    return response;
                case NOT_FOUND:
                    response.put("result", false);
                    response.put("msg", "인증번호가 만료되었거나 발급되지 않았습니다.");
                    return response;
                case MISMATCH:
                default:
                    response.put("result", false);
                    response.put("msg", "인증번호가 일치하지 않습니다.");
                    return response;
            }

            smsOtpService.consume(usCol04, userIdStr);
            String email = user.getUs_col_11() == null ? "" : user.getUs_col_11();
            String token = tokenService.generateToken(email, usCol04, userIdStr);
            String redirect = request.getContextPath()
                    + "/ResetPwd?us_col_01=" + userIdStr
                    + "&inst=" + usCol04
                    + "&token=" + token;

            response.put("result", true);
            response.put("redirect", redirect);
            return response;
        } catch (Exception e) {
            log.error("[findpwd/verify-otp] fail inst={} userId={}", usCol04, usCol02, e);
            response.put("result", false);
            response.put("msg", "인증 요청 중 오류가 발생했습니다.");
            return response;
        }
    }

    @GetMapping({ "ResetPwd", "/ResetPwd" })
    public String resetPwdPage(
            @RequestParam(value = "us_col_01", required = false) String usCol01,
            @RequestParam(value = "inst", required = false) String inst,
            @RequestParam(value = "token", required = false) String token,
            Model model) {
        CsmPasswordResetTokenService.ResetTokenContext tokenContext = tokenService.getTokenContext(token);
        if (token == null
                || token.isBlank()
                || tokenContext == null
                || !isSameValue(tokenContext.userId(), usCol01)
                || !isSameInstValue(tokenContext.inst(), inst)) {
            model.addAttribute("Msg", "유효하지 않거나 만료된 링크입니다.");
            model.addAttribute("redirect", true);
            model.addAttribute("us_col_01", usCol01);
            model.addAttribute("inst", inst);
            model.addAttribute("token", token);
            return "csm/login/ResetPwd";
        }
        model.addAttribute("us_col_01", usCol01);
        model.addAttribute("inst", inst);
        model.addAttribute("token", token);
        return "csm/login/ResetPwd";
    }

    @PostMapping({ "ResetPwd", "/ResetPwd" })
    @ResponseBody
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> requestBody) {
        String usCol01 = requestBody.get("us_col_01");
        String usCol03 = requestBody.get("us_col_03");
        String inst = requestBody.get("inst");
        String token = requestBody.get("token");

        CsmPasswordResetTokenService.ResetTokenContext tokenContext = tokenService.getTokenContext(token);
        if (tokenContext == null) {
            return ResponseEntity.badRequest().body("유효하지 않거나 만료된 링크입니다.");
        }
        if (usCol01 == null || usCol01.isBlank() || usCol03 == null || usCol03.isBlank() || inst == null
                || inst.isBlank()) {
            return ResponseEntity.badRequest().body("비밀번호 변경에 실패했습니다.");
        }
        if (!isSameValue(tokenContext.userId(), usCol01) || !isSameInstValue(tokenContext.inst(), inst)) {
            log.warn("[ResetPwd] token scope mismatch tokenUser={}, reqUser={}, tokenInst={}, reqInst={}",
                    tokenContext.userId(), usCol01, tokenContext.inst(), inst);
            return ResponseEntity.badRequest().body("유효하지 않거나 만료된 링크입니다.");
        }

        try {
            String cryptogram = aes.encrypt(usCol03);
            int userIdx = Integer.parseInt(tokenContext.userId());
            String targetInst = tokenContext.inst();
            int updated = cs.updatePwd(targetInst, userIdx, cryptogram);
            if (updated > 0) {
                tokenService.invalidateToken(token);
                return ResponseEntity.ok("비밀번호 변경에 성공했습니다.");
            }
            return ResponseEntity.badRequest().body("비밀번호 변경에 실패했습니다.");
        } catch (Exception e) {
            log.error("[ResetPwd] fail us_col_01={}, inst={}", usCol01, inst, e);
            return ResponseEntity.badRequest().body("비밀번호 변경에 실패했습니다.");
        }
    }

    @GetMapping({ "my/account", "/my/account" })
    public String myAccount() {
        return "design/my-account";
    }

    @GetMapping({ "logout", "/logout" })
    public String logout(HttpServletRequest request, HttpServletResponse response, HttpSession session,
            @RequestParam(value = "returnTo", required = false) String returnTo,
            @RequestParam(value = "t", required = false) String t) {
        // Read before the session is invalidated below
        Optional<String> back = SsoReturn.recall(request, ssoReturnAllow);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, auth);
        SecurityContextHolder.clearContext();
        // Chat is a standalone public page — return to it, not the mediplat platform.
        if ("chat".equals(returnTo)) {
            String token = t == null ? "" : t.replaceAll("[^A-Za-z0-9]", "");
            return token.isEmpty() ? "redirect:/chat" : "redirect:/chat?t=" + token;
        }
        // Came through SSO from another platform (moduplat): back there, otherwise MediPlat as before
        return "redirect:" + back.orElseGet(this::resolveMediplatRedirectUrl);
    }

    private String resolveMediplatRedirectUrl() {
        String normalized = StringUtils.hasText(mediplatPlatformBaseUrl)
                ? mediplatPlatformBaseUrl.trim()
                : "http://localhost:8082";
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.isBlank() ? "http://localhost:8082" : normalized;
    }

    private String resolveMediplatLoginRedirectUrl() {
        String baseUrl = resolveMediplatRedirectUrl();
        return baseUrl.endsWith("/login") ? baseUrl : baseUrl + "/login";
    }

    private boolean isSameValue(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return left.trim().equals(right.trim());
    }

    private boolean isSameInstValue(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return left.trim().equalsIgnoreCase(right.trim());
    }

    @GetMapping({ "admin", "/admin", "admin/", "/admin/" })
    public String adminPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        Userdata userinfo = ensureUserInfo(session, inst);
        // 관리자(us_col_08 == 1) 권한 체크
        if (userinfo == null || userinfo.getUs_col_08() != 1) {
            model.addAttribute("info", userinfo);
            model.addAttribute("user", Collections.emptyList());
            model.addAttribute("count", 0);
            model.addAttribute("endVar", "on");
            model.addAttribute("st", "");
            model.addAttribute("kw", "");
            model.addAttribute("noAdminAccess", true);
            populateModuleFeatureModel(model, inst);
            return "csm/admin/admin";
        }

        Userdata query = new Userdata();
        query.setUs_col_04(inst);
        List<Userdata> userList = cs.userSelect(query);

        model.addAttribute("info", userinfo);
        model.addAttribute("user", userList != null ? userList : Collections.emptyList());
        model.addAttribute("count", userList != null ? userList.size() : 0);
        model.addAttribute("endVar", "on");
        model.addAttribute("st", "");
        model.addAttribute("kw", "");
        model.addAttribute("noAdminAccess", false);
        populateModuleFeatureModel(model, inst);
        return "csm/admin/admin";
    }

    @GetMapping({ "newuserPopup", "/newuserPopup" })
    @PreAuthorize("hasAuthority('USER:CREATE') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public String newUserPopup(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        Userdata userinfo = ensureUserInfo(session, inst);
        if (userinfo == null || userinfo.getUs_col_08() != 1) {
            return "redirect:/admin";
        }
        model.addAttribute("info", userinfo);
        model.addAttribute("instName", userinfo.getUs_col_05() != null ? userinfo.getUs_col_05() : "");
        return "csm/admin/newUserPopup";
    }

    @GetMapping({ "modifyuserPopup", "/modifyuserPopup" })
    public String modifyUserPopup(
            Model model,
            HttpSession session,
            @RequestParam(value = "us_col_01", required = false) Integer us_col_01,
            @RequestParam(value = "instCode", required = false) String instCode) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        if (us_col_01 == null || us_col_01 <= 0) {
            return "redirect:/admin";
        }
        String targetInst = (instCode == null || instCode.isBlank()) ? inst : instCode;
        Userdata user = cs.userInfo(us_col_01, targetInst);
        model.addAttribute("user", user);
        model.addAttribute("instName", user != null ? user.getUs_col_05() : "");
        return "csm/admin/modifyUserPopup";
    }

    @PostMapping("newuser/post")
    @ResponseBody
    @PreAuthorize("hasAuthority('USER:CREATE') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public Map<String, Object> newUserPost(HttpSession session, Userdata ud) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "msg", "세션 만료");
        }
        Userdata caller = ensureUserInfo(session, inst);
        if (caller == null || caller.getUs_col_08() != 1) {
            return Map.of("result", "0", "msg", "관리자 권한이 필요합니다.");
        }
        if (ud.getUs_col_02() == null || ud.getUs_col_02().isBlank()) {
            return Map.of("result", "0", "msg", "아이디를 입력해주세요.");
        }
        // 중복 아이디 체크
        Userdata exists = cs.loadUserInfo(inst, ud.getUs_col_02());
        if (exists != null) {
            return Map.of("result", "0", "msg", "이미 사용 중인 아이디입니다.");
        }
        ud.setUs_col_04(inst);
        if (ud.getUs_col_07() == null || ud.getUs_col_07().isBlank()) {
            ud.setUs_col_07("y");
        }
        if (ud.getUs_col_09() == 0) {
            ud.setUs_col_09(1);
        }
        // 비밀번호 AES 암호화
        if (ud.getUs_col_03() != null && !ud.getUs_col_03().isBlank()) {
            ud.setUs_col_03(aes.encrypt(ud.getUs_col_03()));
        } else {
            ud.setUs_col_03(null);
        }
        int result = cs.userInsert(ud);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("modifyuserPopup/post")
    @ResponseBody
    @PreAuthorize("hasAuthority('USER:EDIT') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public Map<String, Object> modifyUserPost(HttpSession session, Userdata ud,
            @RequestParam(value = "new_password", required = false) String newPassword) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "msg", "세션 만료");
        }
        Userdata caller = ensureUserInfo(session, inst);
        if (caller == null || caller.getUs_col_08() != 1) {
            return Map.of("result", "0", "msg", "관리자 권한이 필요합니다.");
        }
        ud.setUs_col_04(inst);
        int result = cs.userUpdate(ud);
        // 비밀번호 변경 요청이 있으면 별도 처리
        if (result > 0 && newPassword != null && !newPassword.isBlank()) {
            Userdata pwUd = new Userdata();
            pwUd.setUs_col_01(ud.getUs_col_01());
            pwUd.setUs_col_04(inst);
            pwUd.setUs_col_03(aes.encrypt(newPassword));
            cs.userUpdatePassword(pwUd);
        }
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("user/delete")
    @ResponseBody
    @PreAuthorize("hasAuthority('USER:DELETE') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public Map<String, Object> userDelete(HttpSession session, Userdata ud) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "msg", "세션 만료");
        }
        Userdata caller = ensureUserInfo(session, inst);
        if (caller == null || caller.getUs_col_08() != 1) {
            return Map.of("result", "0", "msg", "관리자 권한이 필요합니다.");
        }
        if (ud.getUs_col_04() == null || ud.getUs_col_04().isBlank()) {
            ud.setUs_col_04(inst);
        }
        int result = cs.userDelete(ud);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @GetMapping({ "core/admin", "/core/admin" })
    public String coreAdminPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        Userdata info = ensureUserInfo(session, inst);
        List<Instdata> list = Optional.ofNullable(cs.coreInstSelect())
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .toList();
        log.info("coreAdminPage inst list size={}", list.size());
        model.addAttribute("info", info);
        model.addAttribute("list", list);
        model.addAttribute("instCount", list.size());
        return "csm/core/admin/admin";
    }

    @GetMapping({ "core/user", "/core/user" })
    public String coreUserPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        return "redirect:/core/admin";
    }

    @GetMapping({ "core/setting", "/core/setting" })
    public String coreSettingPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        Userdata info = ensureUserInfo(session, inst);
        List<Map<String, Object>> template = Optional.ofNullable(cs.coreTemplateSelect())
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .toList();
        List<Instdata> institutions = Optional.ofNullable(cs.coreInstSelect())
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .toList();
        model.addAttribute("info", info);
        model.addAttribute("template", template);
        model.addAttribute("instCount", template.size());
        model.addAttribute("moduleFeatures", moduleFeatureService.getFeatureDefinitions());
        model.addAttribute("moduleFeatureRows", moduleFeatureService.getFeatureRows(institutions));
        return "csm/core/admin/setting";
    }

    @GetMapping({ "core/categorysetting", "/core/categorysetting" })
    public String coreCategorySettingPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        Userdata info = ensureUserInfo(session, inst);
        List<Map<String, Object>> template = Optional.ofNullable(cs.coreTemplateSelect())
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .toList();
        model.addAttribute("info", info);
        model.addAttribute("template", template);
        model.addAttribute("instCount", template.size());
        return "csm/core/admin/categorysetting";
    }

    @GetMapping({ "core/smssetting", "/core/smssetting" })
    public String coreSmsSettingPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        Userdata info = ensureUserInfo(session, inst);
        List<Instdata> list = Optional.ofNullable(cs.coreInstSelect())
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .toList();
        model.addAttribute("info", info);
        model.addAttribute("list", list);
        model.addAttribute("instCount",
                list.stream().filter(i -> i != null && !"core".equalsIgnoreCase(i.getId_col_03())).count());
        model.addAttribute("priceStatus", buildPriceStatusView(list));
        return "csm/core/admin/smssetting";
    }

    @GetMapping({ "core/notice", "/core/notice" })
    public String coreNoticePage(
            @RequestParam(value = "status", defaultValue = "ALL") String status,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            Model model,
            HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        Userdata info = ensureUserInfo(session, inst);
        String selectedStatus = normalizeCoreNoticeStatusParam(status, true);
        String searchKeyword = safeString(keyword).trim();

        List<Map<String, Object>> notices = cs.coreNoticeList(selectedStatus, searchKeyword, 500);
        List<Instdata> institutions = Optional.ofNullable(cs.coreInstSelect())
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getId_col_03() != null && !"core".equalsIgnoreCase(item.getId_col_03()))
                .toList();

        model.addAttribute("info", info);
        model.addAttribute("selectedStatus", selectedStatus);
        model.addAttribute("keyword", searchKeyword);
        model.addAttribute("notices", notices);
        model.addAttribute("institutions", institutions);
        model.addAttribute("noticeCount", notices.size());
        return "csm/core/admin/notice";
    }

    @GetMapping({ "core/notice/detail/{noticeId}", "/core/notice/detail/{noticeId}" })
    @ResponseBody
    public ResponseEntity<?> coreNoticeDetail(
            @PathVariable("noticeId") long noticeId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        Map<String, Object> notice = cs.coreNoticeById(noticeId);
        if (notice == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "공지 정보를 찾을 수 없습니다."));
        }
        return ResponseEntity.ok(Map.of("result", "1", "notice", notice));
    }

    @PostMapping({ "core/notice/save", "/core/notice/save" })
    @ResponseBody
    public ResponseEntity<?> coreNoticeSave(
            HttpSession session,
            @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        try {
            Map<String, Object> payload = new HashMap<>();
            if (body != null) {
                payload.putAll(body);
            }

            if (safeString(readAsString(payload, "createdBy")).isBlank()) {
                payload.put("createdBy", resolveNoticeActor(inst, session));
            }

            List<String> targetInstCodes = toStringList(payload.get("targetInstCodes"));
            if (targetInstCodes.isEmpty()) {
                targetInstCodes = toStringList(payload.get("target_codes_csv"));
            }
            long noticeId = cs.coreNoticeSave(payload, targetInstCodes);
            return ResponseEntity.ok(Map.of("result", "1", "id", noticeId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("result", "0", "message", e.getMessage()));
        } catch (Exception e) {
            log.error("[core/notice/save] fail", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("result", "0", "message", "공지 저장 중 오류가 발생했습니다."));
        }
    }

    @PostMapping({ "core/notice/status", "/core/notice/status" })
    @ResponseBody
    public ResponseEntity<?> coreNoticeStatusUpdate(
            HttpSession session,
            @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        long noticeId = parseLongSafely(body == null ? null : body.get("id"), 0L);
        String status = readAsString(body == null ? Collections.emptyMap() : body, "status").trim();
        if (noticeId <= 0 || status.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("result", "0", "message", "필수값이 누락되었습니다."));
        }
        int updated = cs.coreNoticeUpdateStatus(noticeId, status);
        if (updated <= 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("result", "0", "message", "공지 상태를 변경할 수 없습니다."));
        }
        return ResponseEntity.ok(Map.of("result", "1", "updated", updated));
    }

    // ─────────────────────────────────────────────────────────────────────
    // Update Management (release/maintenance notes) — core admin write side
    // ─────────────────────────────────────────────────────────────────────

    @GetMapping({ "core/updates", "/core/updates" })
    public String coreUpdatesPage(
            @RequestParam(value = "status", defaultValue = "ALL") String status,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            Model model,
            HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        Userdata info = ensureUserInfo(session, inst);
        String selectedStatus = normalizeCoreNoticeStatusParam(status, true);
        String searchKeyword = safeString(keyword).trim();

        List<Map<String, Object>> updates = cs.coreUpdateList(selectedStatus, searchKeyword, 500);

        model.addAttribute("info", info);
        model.addAttribute("selectedStatus", selectedStatus);
        model.addAttribute("keyword", searchKeyword);
        model.addAttribute("updates", updates);
        model.addAttribute("updateCount", updates.size());
        return "csm/core/admin/updates";
    }

    @GetMapping({ "core/updates/detail/{updateId}", "/core/updates/detail/{updateId}" })
    @ResponseBody
    public ResponseEntity<?> coreUpdateDetail(
            @PathVariable("updateId") long updateId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        Map<String, Object> update = cs.coreUpdateById(updateId);
        if (update == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "업데이트 정보를 찾을 수 없습니다."));
        }
        return ResponseEntity.ok(Map.of("result", "1", "update", update));
    }

    @PostMapping({ "core/updates/save", "/core/updates/save" })
    @ResponseBody
    public ResponseEntity<?> coreUpdateSave(
            HttpSession session,
            @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        try {
            Map<String, Object> payload = new HashMap<>();
            if (body != null) {
                payload.putAll(body);
            }
            if (safeString(readAsString(payload, "createdBy")).isBlank()) {
                payload.put("createdBy", resolveNoticeActor(inst, session));
            }
            long updateId = cs.coreUpdateSave(payload);
            return ResponseEntity.ok(Map.of("result", "1", "id", updateId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("result", "0", "message", e.getMessage()));
        } catch (Exception e) {
            log.error("[core/updates/save] fail", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("result", "0", "message", "업데이트 저장 중 오류가 발생했습니다."));
        }
    }

    @PostMapping({ "core/updates/status", "/core/updates/status" })
    @ResponseBody
    public ResponseEntity<?> coreUpdateStatusUpdate(
            HttpSession session,
            @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        long updateId = parseLongSafely(body == null ? null : body.get("id"), 0L);
        String status = readAsString(body == null ? Collections.emptyMap() : body, "status").trim();
        if (updateId <= 0 || status.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("result", "0", "message", "필수값이 누락되었습니다."));
        }
        int updated = cs.coreUpdateUpdateStatus(updateId, status);
        if (updated <= 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("result", "0", "message", "업데이트 상태를 변경할 수 없습니다."));
        }
        return ResponseEntity.ok(Map.of("result", "1", "updated", updated));
    }

    @PostMapping({ "core/updates/delete", "/core/updates/delete" })
    @ResponseBody
    public ResponseEntity<?> coreUpdateDelete(
            HttpSession session,
            @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        long updateId = parseLongSafely(body == null ? null : body.get("id"), 0L);
        if (updateId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("result", "0", "message", "id가 올바르지 않습니다."));
        }
        int deleted = cs.coreUpdateDelete(updateId);
        if (deleted <= 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("result", "0", "message", "업데이트를 찾을 수 없습니다."));
        }
        return ResponseEntity.ok(Map.of("result", "1", "deleted", deleted));
    }

    // ─────────────────────────────────────────────────────────────────────
    // Update Management — user-facing read side
    // ─────────────────────────────────────────────────────────────────────

    @GetMapping({ "updates", "/updates" })
    public String updatesPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        Userdata info = ensureUserInfo(session, inst);
        String userId = resolveNoticeUserId(session);
        List<Map<String, Object>> updates = cs.listPublishedUpdates(inst, userId, 500);
        int unreadCount = cs.countUnreadUpdates(inst, userId);

        model.addAttribute("info", info);
        model.addAttribute("inst", inst);
        model.addAttribute("updates", updates);
        model.addAttribute("updateCount", updates.size());
        model.addAttribute("unreadCount", unreadCount);
        return "design/updates";
    }

    @PostMapping({ "api/updates/{updateId}/read", "/api/updates/{updateId}/read" })
    @ResponseBody
    public ResponseEntity<?> markUpdateRead(
            @PathVariable("updateId") long updateId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }
        String userId = resolveNoticeUserId(session);
        if (userId.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "사용자 정보를 확인할 수 없습니다."));
        }
        Integer userIdx = resolveNoticeUserIdx(session);
        int updated = cs.markUpdateRead(inst, userId, userIdx, updateId);
        int unreadCount = cs.countUnreadUpdates(inst, userId);
        return ResponseEntity.ok(Map.of(
                "result", "1",
                "updated", updated,
                "unreadCount", unreadCount));
    }

    @GetMapping({ "api/updates-popup", "/api/updates-popup" })
    @ResponseBody
    public List<Map<String, Object>> getUpdatesPopup(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return List.of();
        if (isCoreInst(inst)) return List.of();
        String userId = resolveNoticeUserId(session);
        if (userId.isBlank()) return List.of();
        List<Map<String, Object>> updates = cs.listUnreadPopupUpdates(inst, userId, 5);
        return updates == null ? List.of() : updates;
    }

    @GetMapping({ "core/newinstPopup", "/core/newinstPopup" })
    public String coreNewInstPopup(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        model.addAttribute("info", ensureUserInfo(session, inst));
        return "csm/core/admin/newinstPopup";
    }

    @GetMapping({ "core/newuserPopup", "/core/newuserPopup" })
    public String coreNewUserPopup(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        return "redirect:/core/admin";
    }

    @GetMapping({ "core/modifyinstPopup", "/core/modifyinstPopup" })
    public String coreModifyInstPopup(
            Model model,
            HttpSession session,
            @RequestParam("code") String instCode) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return "redirect:/login";
        }
        model.addAttribute("info", ensureUserInfo(session, inst));
        model.addAttribute("instdata", cs.coreInstFindByCode(instCode));
        return "csm/core/admin/modifyinstPopup";
    }

    @PostMapping("core/inst/post")
    @ResponseBody
    public Map<String, Object> coreInstInsert(HttpSession session, Instdata id) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        // **형식 검증은 INSERT 앞이다.** 코드가 테이블 이름에 박히므로
        // 등록 후에는 사실상 바꿀 수 없다 — 입력 시점이 유일한 방어선이다.
        try {
            String validated = CsmSchemaBootstrapService.requireValidInstCode(id.getId_col_03());
            id.setId_col_03(validated);
        } catch (CsmSchemaBootstrapService.InvalidInstCodeException e) {
            return Map.of("result", "0", "msg", e.getMessage());
        }

        int result = cs.coreInstInsert(id);
        if (result > 0 && id != null && id.getId_col_03() != null && !id.getId_col_03().isBlank()) {
            try {
                cs.createCoreInstSchemaTables(id.getId_col_03());
            } catch (Exception e) {
                log.error("coreInstInsert schema creation failed. inst={}", id.getId_col_03(), e);
                return Map.of("result", "0", "msg", "기관 생성 후 테이블 생성에 실패했습니다.");
            }
        }
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/inst/update")
    @ResponseBody
    public Map<String, Object> coreInstUpdate(HttpSession session, Instdata id) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        int result = cs.coreInstUpdate(id);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/inst/delete")
    @ResponseBody
    public Map<String, Object> coreInstDelete(HttpSession session, @RequestParam("id_col_01") int idCol01) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        int result = cs.coreInstDelete(idCol01);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/inst/schema/status")
    @ResponseBody
    public Map<String, Object> coreInstSchemaStatus(
            HttpSession session,
            @RequestParam("instCode") @NotBlank @jakarta.validation.constraints.Pattern(regexp = "^[A-Za-z0-9_]{2,20}$", message = "기관코드 형식이 올바르지 않습니다.") String instCode) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        try {
            Map<String, Object> status = cs.inspectCoreInstSchema(instCode);
            Map<String, Object> response = new HashMap<>();
            response.put("result", "1");
            response.put("status", status);
            return response;
        } catch (IllegalArgumentException e) {
            return Map.of("result", "0", "msg", "기관코드 형식이 올바르지 않습니다.");
        } catch (Exception e) {
            log.error("[core/inst/schema/status] fail instCode={}", instCode, e);
            return Map.of("result", "0", "msg", "점검 중 오류가 발생했습니다.");
        }
    }

    @PostMapping("core/inst/schema/repair")
    @ResponseBody
    public Map<String, Object> coreInstSchemaRepair(
            HttpSession session,
            @RequestParam("instCode") @NotBlank @jakarta.validation.constraints.Pattern(regexp = "^[A-Za-z0-9_]{2,20}$", message = "기관코드 형식이 올바르지 않습니다.") String instCode) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        try {
            Map<String, Object> repairResult = cs.repairCoreInstSchema(instCode);
            Map<String, Object> response = new HashMap<>();
            response.put("result", "1");
            response.put("repair", repairResult);
            return response;
        } catch (IllegalArgumentException e) {
            return Map.of("result", "0", "msg", "기관코드 형식이 올바르지 않습니다.");
        } catch (Exception e) {
            log.error("[core/inst/schema/repair] fail instCode={}", instCode, e);
            return Map.of("result", "0", "msg", "복구 중 오류가 발생했습니다.");
        }
    }

    @PostMapping("core/modifyinst/post/{id_col_01}")
    @ResponseBody
    public Map<String, Object> coreModifyInstPost(
            HttpSession session,
            @PathVariable("id_col_01") int idCol01,
            Instdata id) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        id.setId_col_01(idCol01);
        int result = cs.coreInstUpdate(id);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/instfind")
    @ResponseBody
    public Map<String, Object> coreInstNumberFind(HttpSession session, @RequestParam("id_col_02") String instName) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        String instNumber = cs.coreInstNumberFind(instName);
        return Map.of("instNumber", instNumber == null ? "" : instNumber);
    }

    @PostMapping("core/newuser/post")
    @ResponseBody
    public Map<String, Object> coreNewUserPost(HttpSession session, Userdata ud,
            @RequestParam Map<String, String> raw) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", false, "msg", "권한 없음");
        }
        if (ud.getUs_col_04() == null || ud.getUs_col_04().isBlank()
                || ud.getUs_col_02() == null || ud.getUs_col_02().isBlank()) {
            return Map.of("result", false, "msg", "필수값 누락");
        }
        Userdata exists = cs.loadUserInfo(ud.getUs_col_04(), ud.getUs_col_02());
        if (exists != null) {
            return Map.of("result", false, "msg", "이미 등록된 아이디입니다.");
        }

        if (ud.getUs_col_03() != null && !ud.getUs_col_03().isBlank()) {
            ud.setUs_col_03(aes.encrypt(ud.getUs_col_03()));
        } else {
            ud.setUs_col_03(null);
        }
        if (ud.getUs_col_07() == null || ud.getUs_col_07().isBlank()) {
            ud.setUs_col_07("y");
        }
        if (ud.getUs_col_09() == 0) {
            ud.setUs_col_09(1);
        }
        // 이 폼으로는 PLATFORM_ADMIN(0) 계정 생성 불가 — 최소 기관관리자(1)로 제한
        if (ud.getUs_col_08() <= 0) {
            ud.setUs_col_08(1);
        }
        int ins = cs.userInsert(ud);
        if (ins <= 0) {
            return Map.of("result", false, "msg", "사용자 생성 실패");
        }

        UserdataCs us = new UserdataCs();
        us.setUs_col_01(ud.getUs_col_02());
        us.setUs_col_02(ud.getUs_col_04());
        us.setUs_col_03(ud.getUs_col_05());
        us.setUs_col_04(ud.getUs_col_06());
        us.setUs_col_05(ud.getUs_col_10());
        us.setUs_col_06(ud.getUs_col_11());
        us.setUs_col_07(raw.getOrDefault("id_col_07", ""));
        cs.newuserInsertCs(us);

        return Map.of("result", true);
    }

    @PostMapping("core/user/update")
    @ResponseBody
    public Map<String, Object> coreUserUpdate(HttpSession session, Userdata ud) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        if (ud.getUs_col_04() == null || ud.getUs_col_04().isBlank()) {
            return Map.of("result", "0", "msg", "기관코드 누락");
        }
        if (ud.getUs_col_03() != null && !ud.getUs_col_03().isBlank()) {
            ud.setUs_col_03(aes.encrypt(ud.getUs_col_03()));
        }
        int result = cs.userUpdate(ud);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/user/delete")
    @ResponseBody
    public Map<String, Object> coreUserDelete(
            HttpSession session,
            @RequestParam("id") int id,
            @RequestParam("us_col_02") String targetInst,
            @RequestParam("us_col_01") String targetUserId) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "msg", "권한 없음");
        }
        cs.userDeleteCs(id);
        cs.userDeleteByUsername(targetInst, targetUserId);
        return Map.of("result", "1");
    }

    @PostMapping("core/setting/templateInsert")
    @ResponseBody
    public Map<String, Object> coreTemplateInsert(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "message", "권한 없음");
        }
        String name = Objects.toString(body.get("name"), "").trim();
        String description = Objects.toString(body.get("description"), "").trim();
        if (name.isBlank()) {
            return Map.of("result", "0", "message", "템플릿명을 입력해주세요.");
        }
        int result = cs.coreTemplateInsert(name, description);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/setting/templateModify")
    @ResponseBody
    public Map<String, Object> coreTemplateModify(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "message", "권한 없음");
        }
        int idx = Integer.parseInt(Objects.toString(body.get("idx"), "0"));
        String name = Objects.toString(body.get("name"), "").trim();
        String description = Objects.toString(body.get("description"), "").trim();
        if (idx <= 0 || name.isBlank()) {
            return Map.of("result", "0", "message", "필수값 누락");
        }
        int result = cs.coreTemplateModify(idx, name, description);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/setting/templateDelete")
    @ResponseBody
    public Map<String, Object> coreTemplateDelete(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "message", "권한 없음");
        }
        int idx = Integer.parseInt(Objects.toString(body.get("idx"), "0"));
        if (idx <= 0) {
            return Map.of("result", "0", "message", "템플릿 idx 오류");
        }
        int result = cs.coreTemplateDelete(idx);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("core/setting/moduleFeatureUpdate")
    @ResponseBody
    public Map<String, Object> coreModuleFeatureUpdate(
            HttpSession session,
            @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return Map.of("result", "0", "message", "권한 없음");
        }
        String instCode = Objects.toString(body.get("instCode"), "").trim();
        String featureCode = Objects.toString(body.get("featureCode"), "").trim();
        boolean enabled = Boolean.parseBoolean(Objects.toString(body.get("enabled"), "false"));
        Userdata info = ensureUserInfo(session, inst);
        try {
            moduleFeatureService.updateFeature(
                    instCode,
                    featureCode,
                    enabled,
                    info == null ? "" : safeString(info.getUs_col_02()).trim());
            return Map.of("result", "1");
        } catch (IllegalArgumentException e) {
            return Map.of("result", "0", "message", e.getMessage());
        } catch (Exception e) {
            log.error("[core/setting/moduleFeatureUpdate] fail instCode={}, featureCode={}", instCode, featureCode, e);
            return Map.of("result", "0", "message", "기능 상태 변경 중 오류가 발생했습니다.");
        }
    }

    /**
     * ⛔ <b>단가 수정은 폐지됐다 (CSM-2).</b> 단가 마스터는 MediCast 로 넘어갔다 (ADR-003).
     *
     * <p>── 왜 매핑을 남겨 두나 ──
     * 지우면 404 가 되고, 예전 탭·북마크에서 호출한 사람은 <b>"경로가 없다"</b> 만 보게 된다.
     * 왜 안 되는지 알 수 없다. 410 Gone 은 <b>"있었지만 없앴다"</b> 는 뜻이라 정확하다.
     *
     * <p>── 왜 화면만 막지 않았나 ──
     * 버튼만 없애고 이 엔드포인트를 두면 <b>막았다고 믿는데 안 막힌 상태</b>가 된다.
     * "비상시 API 직접 호출로 대응" 도 성립하지 않는다 — 고쳐도 <b>다음 폴링(5분)이
     * 덮어쓴다</b>. 비상 절차는 {@code docs/prod-deploy-checklist.md} §9.5 에 따로 있다.
     *
     * <p>── 없어지는 경로 중 하나는 특히 위험했다 ──
     * {@code corePriceInsertAll} 은 <b>{@code WHERE} 절이 없는 UPDATE</b> 였다.
     * "전체 단가 등록" 모달에서 한 번 저장하면 <b>모든 병원의 단가가 한꺼번에</b> 바뀐다.
     * 실수 한 번의 영향 범위가 전 기관이었다.
     */
    @PostMapping("core/smssetting/priceInsert")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> coreSmsPriceInsert(HttpSession session,
            @RequestBody(required = false) Instdata id) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("result", "0", "message", "권한 없음"));
        }
        log.warn("[core/smssetting/priceInsert] 폐지된 단가 수정 호출 inst={} target={}",
                inst, id == null ? "(none)" : id.getId_col_03());
        return ResponseEntity.status(HttpStatus.GONE).body(Map.of(
                "result", "0",
                "message", "단가는 MediCast 에서 관리합니다. 이 화면에서는 수정할 수 없습니다."));
    }

    @GetMapping("core/setting/maincategory/{templateIdx}")
    @ResponseBody
    public ResponseEntity<?> coreMainCategory(HttpSession session, @PathVariable int templateIdx) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");
        }
        return ResponseEntity.ok(cs.coreTemplateMainSelect(templateIdx));
    }

    @GetMapping("core/setting/subcategory/{mainCategoryId}")
    @ResponseBody
    public ResponseEntity<?> coreSubCategory(HttpSession session, @PathVariable int mainCategoryId) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");
        }
        return ResponseEntity.ok(cs.coreTemplateSubSelect(mainCategoryId));
    }

    @GetMapping("core/setting/options/{subcategoryId}")
    @ResponseBody
    public ResponseEntity<?> coreOptions(HttpSession session, @PathVariable int subcategoryId) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");
        }
        return ResponseEntity.ok(cs.coreTemplateOptionSelect(subcategoryId));
    }

    @PostMapping("core/setting/category1")
    @ResponseBody
    public ResponseEntity<?> coreCategory1Insert(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        int templateIdx = Integer.parseInt(Objects.toString(body.get("template_idx"), "0"));
        String name = Objects.toString(body.get("main_col_01"), "").trim();
        if (templateIdx <= 0 || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }
        int turn = cs.coreTemplateMainSelect(templateIdx).size() + 1;
        cs.coreTemplateMainInsert(templateIdx, name, turn);
        return ResponseEntity.ok(Map.of("message", "ok"));
    }

    @PostMapping("core/setting/category2")
    @ResponseBody
    public ResponseEntity<?> coreCategory2Insert(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        int mainIdx = Integer
                .parseInt(Objects.toString(body.get("main_idx"), Objects.toString(body.get("hiddenid"), "0")));
        String name = Objects.toString(body.get("sub_col_01"), Objects.toString(body.get("cc_col_02"), "")).trim();
        int chk = parseIntSafely(body.get("sub_col_02"), parseBool01(body.get("checkbox")));
        int rad = parseIntSafely(body.get("sub_col_03"), parseBool01(body.get("radio")));
        int txt = parseIntSafely(body.get("sub_col_04"), parseBool01(body.get("textbox")));
        int sel = parseIntSafely(body.get("sub_col_05"), parseBool01(body.get("selectbox")));
        if (mainIdx <= 0 || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }
        int turn = cs.coreTemplateSubSelect(mainIdx).size() + 1;
        cs.coreTemplateSubInsert(mainIdx, name, chk, rad, txt, sel, turn);
        return ResponseEntity.ok(Map.of("message", "ok"));
    }

    @PostMapping("core/setting/options/insert")
    @ResponseBody
    public ResponseEntity<?> coreOptionsInsert(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        int subIdx = Integer
                .parseInt(Objects.toString(body.get("subCategoryId"), Objects.toString(body.get("sub_idx"), "0")));
        Object rawOptions = body.get("options");
        if (subIdx <= 0 || !(rawOptions instanceof List<?> list) || list.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }
        int turnBase = cs.coreTemplateOptionSelect(subIdx).size();
        int i = 1;
        for (Object o : list) {
            String option = Objects.toString(o, "").trim();
            if (option.isBlank())
                continue;
            cs.coreTemplateOptionInsert(subIdx, option, turnBase + i);
            i++;
        }
        return ResponseEntity.ok(Map.of("message", "ok"));
    }

    @PostMapping("core/setting/addOptions")
    @ResponseBody
    public ResponseEntity<?> coreAddOptionsAlias(HttpSession session, @RequestBody Map<String, Object> body) {
        return coreOptionsInsert(session, body);
    }

    @PostMapping("core/setting/{type}/delete")
    @ResponseBody
    public ResponseEntity<?> coreCategoryDelete(HttpSession session, @PathVariable String type,
            @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        int idx = Integer.parseInt(Objects.toString(body.get("idx"), "0"));
        if (idx <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "idx 오류"));
        }
        int result = 0;
        if ("main".equals(type) || "parent".equals(type)) {
            result = cs.coreTemplateMainDeleteCascade(idx);
        } else if ("sub".equals(type) || "child".equals(type)) {
            result = cs.coreTemplateSubDeleteCascade(idx);
        } else if ("option".equals(type) || "select".equals(type)) {
            result = cs.coreTemplateOptionDelete(idx);
        } else {
            return ResponseEntity.badRequest().body(Map.of("message", "잘못된 type"));
        }
        return ResponseEntity.ok(Map.of("result", result > 0 ? "1" : "0"));
    }

    @PostMapping("core/setting/modifyCategory")
    @ResponseBody
    public ResponseEntity<?> coreModifyCategory(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        String type = Objects.toString(body.get("type"), "");
        int id = Integer.parseInt(Objects.toString(body.get("id"), "0"));
        String inputValue = Objects.toString(body.get("inputValue"), "").trim();
        if (id <= 0 || inputValue.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }
        int result = 0;
        if ("main".equals(type) || "parent".equals(type)) {
            result = cs.coreTemplateMainUpdate(id, inputValue);
        } else if ("sub".equals(type) || "child".equals(type)) {
            Integer chk = parseNullableBool01(body.get("sub_col_02"));
            Integer rad = parseNullableBool01(body.get("sub_col_03"));
            Integer txt = parseNullableBool01(body.get("sub_col_04"));
            Integer sel = parseNullableBool01(body.get("sub_col_05"));
            result = cs.coreTemplateSubUpdateWithFlags(id, inputValue, chk, rad, txt, sel);
        } else if ("option".equals(type) || "select".equals(type)) {
            result = cs.coreTemplateOptionUpdate(id, inputValue);
        }
        return ResponseEntity.ok(Map.of("result", result > 0 ? "1" : "0"));
    }

    @PostMapping("core/setting/saveCategoryOrder")
    @ResponseBody
    public ResponseEntity<?> coreSaveCategoryOrder(HttpSession session, @RequestBody List<Map<String, Object>> rows) {
        String inst = ensureInst(session);
        if (!isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        for (Map<String, Object> r : rows) {
            if (r == null)
                continue;
            String type = Objects.toString(r.get("type"), "");
            int id = Integer.parseInt(Objects.toString(r.get("id"), Objects.toString(r.get("idx"), "0")));
            int turn = Integer.parseInt(Objects.toString(r.get("order"), Objects.toString(r.get("turn"), "0")));
            if (id <= 0 || turn < 0)
                continue;
            if ("main".equals(type) || "parent".equals(type)) {
                cs.coreTemplateMainTurnUpdate(id, turn);
            } else if ("sub".equals(type) || "child".equals(type)) {
                cs.coreTemplateSubTurnUpdate(id, turn);
            } else if ("option".equals(type) || "select".equals(type)) {
                cs.coreTemplateOptionTurnUpdate(id, turn);
            }
        }
        return ResponseEntity.ok(Map.of("result", "1"));
    }

    @GetMapping({ "getSubcategories", "/getSubcategories" })
    @ResponseBody
    public ResponseEntity<?> getSubcategories(HttpSession session, @RequestParam("categoryId") int categoryId) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        return ResponseEntity.ok(cs.getSubcategories(inst, categoryId));
    }

    @GetMapping({ "getOptions", "/getOptions" })
    @ResponseBody
    public ResponseEntity<?> getOptions(HttpSession session, @RequestParam("categoryId") int categoryId) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        return ResponseEntity.ok(cs.getOptions(inst, categoryId));
    }

    @GetMapping({ "getMajorCategories", "/getMajorCategories" })
    @ResponseBody
    public ResponseEntity<?> getMajorCategories(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        return ResponseEntity.ok(cs.selectCategory1(inst));
    }

    @PostMapping({ "setting/category1", "/setting/category1" })
    @ResponseBody
    public ResponseEntity<?> settingCategory1Insert(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }

        String name = readAsString(body, "cc_col_02", "main_col_01", "name").trim();
        if (name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "상담항목명을 입력해주세요."));
        }

        var row = cs.insertCategory1(inst, name);
        return ResponseEntity.ok(Map.of("message", "ok", "data", row));
    }

    @PostMapping({ "setting/category2", "/setting/category2" })
    @ResponseBody
    public ResponseEntity<?> settingCategory2Insert(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }

        int mainId = parseIntSafely(body.get("hiddenid"), parseIntSafely(body.get("main_idx"),
                parseIntSafely(body.get("cc_col_03"), 0)));
        String name = readAsString(body, "cc_col_02", "sub_col_01", "name").trim();
        int chk = parseIntSafely(body.get("sub_col_02"), parseBool01(body.get("checkbox")));
        int rad = parseIntSafely(body.get("sub_col_03"), parseBool01(body.get("radio")));
        int txt = parseIntSafely(body.get("sub_col_04"), parseBool01(body.get("textbox")));
        int sel = parseIntSafely(body.get("sub_col_05"), parseBool01(body.get("selectbox")));

        if (mainId <= 0 || name.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }

        var row = cs.insertCategory2(inst, mainId, name, chk, rad, txt, sel);
        List<String> options = toStringList(body.get("options"));
        if (sel == 1 && !options.isEmpty()) {
            cs.insertCategory3(inst, row.getCc_col_01(), row.getCc_col_02(), options);
        }
        return ResponseEntity.ok(Map.of("message", "ok", "data", row));
    }

    @PostMapping({ "setting/category3", "/setting/category3" })
    @ResponseBody
    public ResponseEntity<?> settingCategory3Insert(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }

        int subId = parseIntSafely(body.get("cc_col_04"),
                parseIntSafely(body.get("subCategoryId"), parseIntSafely(body.get("sub_idx"), 0)));
        String label = readAsString(body, "cc_col_02", "name").trim();
        List<String> options = toStringList(body.get("cc_col_03"));
        if (subId <= 0 || (label.isBlank() && options.isEmpty())) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }

        cs.insertCategory3(inst, subId, label, options);
        return ResponseEntity.ok(Map.of("message", "ok", "data", cs.getOptions(inst, subId)));
    }

    @PostMapping({ "setting/categoryDelete", "/setting/categoryDelete", "csm/setting/categoryDelete",
            "/csm/setting/categoryDelete" })
    @ResponseBody
    public ResponseEntity<?> settingCategoryDelete(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }

        String type = readAsString(body, "type");
        int id = parseIntSafely(body.get("id"), parseIntSafely(body.get("idx"), 0));
        if (id <= 0 || type.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }

        int result = cs.deleteCategory(inst, type, id);
        return ResponseEntity.ok(Map.of("result", result > 0 ? "1" : "0"));
    }

    @PostMapping({ "setting/modifyCategory", "/setting/modifyCategory", "setting/categoryModify",
            "/setting/categoryModify", "csm/setting/categoryModify", "/csm/setting/categoryModify" })
    @ResponseBody
    public ResponseEntity<?> settingModifyCategory(HttpSession session, @RequestBody Map<String, Object> body) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }

        String type = readAsString(body, "type");
        int id = parseIntSafely(body.get("id"),
                parseIntSafely(body.get("cc_col_01"), parseIntSafely(body.get("idx"), 0)));
        String inputValue = readAsString(body, "inputValue", "cc_col_02", "name").trim();
        Integer chk = parseNullableBool01(body.get("sub_col_02"));
        Integer rad = parseNullableBool01(body.get("sub_col_03"));
        Integer txt = parseNullableBool01(body.get("sub_col_04"));
        Integer sel = parseNullableBool01(body.get("sub_col_05"));

        if (chk == null && body.containsKey("checkbox")) {
            chk = parseBool01(body.get("checkbox"));
        }
        if (rad == null && body.containsKey("radio")) {
            rad = parseBool01(body.get("radio"));
        }
        if (txt == null && body.containsKey("textbox")) {
            txt = parseBool01(body.get("textbox"));
        }
        if (sel == null && body.containsKey("selectbox")) {
            sel = parseBool01(body.get("selectbox"));
        }

        if (id <= 0 || type.isBlank() || inputValue.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "필수값 누락"));
        }

        int result = cs.modifyCategory(inst, type, id, inputValue, chk, rad, txt, sel);
        return ResponseEntity.ok(Map.of("result", result > 0 ? "1" : "0"));
    }

    @PostMapping({ "setting/saveCategoryOrder", "/setting/saveCategoryOrder" })
    @ResponseBody
    public ResponseEntity<?> settingSaveCategoryOrder(HttpSession session,
            @RequestBody List<Map<String, Object>> rows) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }
        if (rows == null || rows.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "저장할 순서 데이터가 없습니다."));
        }

        List<Map<String, Object>> normalized = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (row == null) {
                continue;
            }
            String type = readAsString(row, "type").trim().toLowerCase(Locale.ROOT);
            int id = parseIntSafely(row.get("id"), parseIntSafely(row.get("idx"), 0));
            if (id <= 0) {
                if ("parent".equals(type) || "main".equals(type)) {
                    id = parseIntSafely(row.get("categoryId"), 0);
                } else if ("child".equals(type) || "sub".equals(type)) {
                    id = parseIntSafely(row.get("subcategoryId"), 0);
                } else if ("option".equals(type) || "select".equals(type)) {
                    id = parseIntSafely(row.get("itemId"), parseIntSafely(row.get("subcategoryId"), 0));
                }
            }
            int order = parseIntSafely(row.get("order"), parseIntSafely(row.get("turn"), 0));
            if (id <= 0) {
                continue;
            }
            Map<String, Object> mapped = new HashMap<>();
            mapped.put("type", type);
            mapped.put("id", id);
            mapped.put("order", order);
            normalized.add(mapped);
        }

        int updated = cs.saveCategoryOrder(inst, normalized);
        return ResponseEntity.ok(Map.of("result", updated > 0 ? "1" : "0", "updated", updated));
    }

    /** JSON 반환 (무한스크롤 등 AJAX) */
    // @GetMapping(value = "/list", params = "requestType=json")
    // @ResponseBody
    // public ResponseEntity<Map<String, Object>> listJson(
    // HttpSession session,
    // Criteria cri,
    // @RequestParam(value = "dateRange", defaultValue = "") String dateRange,
    // @RequestParam(value = "searchType", defaultValue = "") String searchType,
    // @RequestParam(value = "keyword", defaultValue = "") String keyword,
    // @RequestParam(value = "end", defaultValue = "on") String end,
    // @RequestParam(value = "page", defaultValue = "1") int page,
    // @RequestParam(value = "perPageNum", defaultValue = "30") int perPageNum) {

    // String inst = ensureInst(session);
    // if (inst == null) {
    // return ResponseEntity.status(401)
    // .body(Map.of("success", false, "message", "세션이 만료되었습니다."));
    // }

    // bindCriteria(cri, inst, page, perPageNum, dateRange, searchType, keyword,
    // end);

    // List<CounselData> cslist = cs.searchCounselData(cri);
    // int totalCnt = cs.CounselListCnt(cri);

    // // 데이터가 없을 경우 처리
    // if (cslist.isEmpty()) {
    // Map<String, Object> body = new HashMap<>();
    // body.put("success", true);
    // body.put("cslist", Collections.emptyList());
    // body.put("hasMore", false);
    // body.put("orderItems", cs.getOrderItems(inst));
    // body.put("innerContentItems", cs.getInnerContentItems(inst));
    // return ResponseEntity.ok(body);
    // }

    // postProcessDecryptAndMask(cslist, inst);

    // boolean hasMore = (page * perPageNum) < totalCnt;

    // Map<String, Object> body = new HashMap<>();
    // body.put("success", true);
    // body.put("cslist", cslist);
    // body.put("hasMore", hasMore);
    // body.put("orderItems", cs.getOrderItems(inst));
    // body.put("innerContentItems", cs.getInnerContentItems(inst));

    // return ResponseEntity.ok(body);
    // }
    @GetMapping(value = "counsel/list", params = "!requestType", produces = "text/html")
    @PreAuthorize("hasAuthority('COUNSEL_LIST:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public ModelAndView getCounselListView(
            HttpSession session, HttpServletRequest req, Criteria cri,
            @RequestParam(value = "dateRange", defaultValue = "") String dateRange,
            @RequestParam(value = "startDate", defaultValue = "") String startDate,
            @RequestParam(value = "endDate", defaultValue = "") String endDate,
            @RequestParam(value = "status", defaultValue = "all") String status,
            @RequestParam(value = "pathType", defaultValue = "all") String pathType,
            @RequestParam(value = "searchType", defaultValue = "") String searchType,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "end", defaultValue = "on") String end,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "30") int perPageNum,
            @RequestParam(value = "quickFilter", defaultValue = "all") String quickFilter) {

        ModelAndView mv = new ModelAndView();
        String inst = ensureInst(session);
        if (inst == null)
            return new ModelAndView("redirect:/login");

        bindCriteria(cri, inst, page, perPageNum, dateRange, startDate, endDate, status, pathType, searchType, keyword,
                end);

        // 상단 빠른필터별 건수(검색 필터 기준 분해) — 활성 필터와 무관하게 항상 3종 계산
        cri.setQuickFilter("all");
        int totalCnt = cs.CounselListCnt(cri);
        cri.setQuickFilter("today");
        int todayCnt = cs.CounselListCnt(cri);
        cri.setQuickFilter("incomplete");
        int incompleteCnt = cs.CounselListCnt(cri);

        // 목록은 활성 빠른필터 기준 첫 페이지만(LIMIT) 조회 — 이후는 무한 스크롤로 로드
        // perPageNum+1건을 읽어 다음 페이지 유무를 직접 판정한다(카운트와 무관하게 정확)
        cri.setQuickFilter(quickFilter);
        cri.setProbeExtra(true);
        List<CounselData> cslist = cs.searchCounselData(cri);
        if (cslist == null) cslist = Collections.emptyList();
        boolean hasMore = cslist.size() > cri.getPerPageNum();
        if (hasMore) {
            cslist = new ArrayList<>(cslist.subList(0, cri.getPerPageNum()));
        }
        postProcessDecryptAndMask(cslist, inst, cri.getSearchType(), cri.getKeyword());

        List<Map<String, Object>> queueItems = listCounselReservationQueueItems(inst);

        Set<String> hiddenListColumns = getHiddenListColumns();
        List<Map<String, Object>> orderItems = normalizeDynamicOrderItemComments(
                inst, filterListSettingItems(cs.getOrderItems(inst), hiddenListColumns));
        List<Map<String, Object>> innerContentItems = buildListSettingInnerContentItems(
                inst, orderItems, hiddenListColumns);
        List<Map<String, Object>> recordItems = toRowMaps(cslist, orderItems, inst);

        Counsel_phone cp = new Counsel_phone();
        cp.setInst(inst);
        List<Map<String, String>> phOptions = Optional.ofNullable(cs.selectPhone(cp)).orElse(Collections.emptyList())
                .stream().filter(Objects::nonNull)
                .map(p -> {
                    String num = safeString(p.getPhone_num()).trim();
                    if (num.isEmpty()) return null;
                    String name = safeString(p.getPhone_name()).trim();
                    Map<String, String> m = new java.util.LinkedHashMap<>();
                    m.put("value", num);
                    m.put("text", "(" + (name.isEmpty() ? "미지정" : name) + ") " + num);
                    return m;
                }).filter(Objects::nonNull).collect(Collectors.toList());

        mv.addObject("queueItems", queueItems);
        mv.addObject("recordItems", recordItems);
        mv.addObject("orderItems", orderItems != null ? orderItems : List.of());
        mv.addObject("innerContentItems", innerContentItems != null ? innerContentItems : List.of());
        mv.addObject("cnt", totalCnt);
        mv.addObject("todayCnt", todayCnt);
        mv.addObject("incompleteCnt", incompleteCnt);
        mv.addObject("hasMore", hasMore);
        mv.addObject("quickFilter", cri.getQuickFilter());
        mv.addObject("perPageNum", perPageNum);
        mv.addObject("cri", cri);
        mv.addObject("statusOptions", cs.getCounselStatusOptions(inst));
        mv.addObject("pathTypeOptions", cs.getCounselPathTypeOptions(inst));
        mv.addObject("phOptions", phOptions);
        mv.setViewName("design/consultation-list");
        return mv;
    }

    @GetMapping(value = "counsel/list", params = "requestType=json", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getCounselListJson(
            HttpSession session, HttpServletRequest request, Criteria cri,
            @RequestParam(value = "dateRange", defaultValue = "") String dateRange,
            @RequestParam(value = "startDate", defaultValue = "") String startDate,
            @RequestParam(value = "endDate", defaultValue = "") String endDate,
            @RequestParam(value = "status", defaultValue = "all") String status,
            @RequestParam(value = "pathType", defaultValue = "all") String pathType,
            @RequestParam(value = "searchType", defaultValue = "") String searchType,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "end", defaultValue = "on") String end,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "30") int perPageNum,
            @RequestParam(value = "quickFilter", defaultValue = "all") String quickFilter) {

        log.warn(
                "[JSON] /counsel/list ENTER page={} perPageNum={} range={} start={} endDate={} status={} pathType={} st={} kw='{}' end={} qf={}",
                page, perPageNum, dateRange, startDate, endDate, status, pathType, searchType, keyword, end, quickFilter);

        String inst = ensureInst(session);
        if (inst == null) {
            log.warn("[JSON] no inst in session → redirect");
            return Map.of("success", false, "redirect", loginRedirectPath(request));
        }

        bindCriteria(cri, inst, page, perPageNum, dateRange, startDate, endDate, status, pathType, searchType, keyword,
                end);
        cri.setQuickFilter(quickFilter);

        // 1) 조회 — perPageNum+1건을 읽어 다음 페이지 유무를 직접 판정한다(카운트 쿼리 불필요)
        cri.setProbeExtra(true);
        List<CounselData> raw = cs.searchCounselData(cri);
        if (raw == null)
            raw = List.of();

        // 2) null 요소 제거 + 로깅
        int before = raw.size();
        List<CounselData> cslist = new ArrayList<>(raw);
        int nulls = 0;
        for (int i = cslist.size() - 1; i >= 0; i--) {
            if (cslist.get(i) == null) {
                nulls++;
                log.warn("[JSON] dao returned NULL element at index {}", i);
                cslist.remove(i);
            }
        }

        // 2-1) 초과분 1건은 "더 있다"는 신호일 뿐이므로 잘라낸다
        boolean hasMore = cslist.size() > cri.getPerPageNum();
        if (hasMore) {
            cslist = new ArrayList<>(cslist.subList(0, cri.getPerPageNum()));
        }

        // 3) 복호화/마스킹
        postProcessDecryptAndMask(cslist, inst, cri.getSearchType(), cri.getKeyword());

        // 4) 화면 컬럼 메타
        Set<String> hiddenListColumns = getHiddenListColumns();
        List<Map<String, Object>> orderItems = normalizeDynamicOrderItemComments(
                inst,
                filterListSettingItems(cs.getOrderItems(inst), hiddenListColumns));
        List<Map<String, Object>> innerContentItems = buildListSettingInnerContentItems(inst, orderItems,
                hiddenListColumns);

        // 5) 직렬화 안전한 맵으로 변환 (byte[] 등 제거)
        List<Map<String, Object>> rows = toRowMaps(cslist, orderItems, inst);

        log.warn("[JSON] dao size={} first={}", (raw == null ? -1 : raw.size()),
                (raw != null && !raw.isEmpty() ? raw.get(0) : null));

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("hasMore", hasMore);
        body.put("cslist", rows); // ★ 이제 null 없이, 평평한 맵 구조로 내려감
        body.put("orderItems", orderItems != null ? orderItems : List.of());
        body.put("innerContentItems", innerContentItems != null ? innerContentItems : List.of());

        log.warn("[JSON] /counsel/list EXIT rows={} (from={} nulls={}) hasMore={} orderItems.size={}",
                rows.size(), before, nulls, hasMore, (orderItems != null ? orderItems.size() : -1));
        log.warn("[JSON] sample row0 = {}", rows.isEmpty() ? null : rows.get(0));
        return body;
    }

    /** 월별 캘린더 전용: 보고 있는 달(ym=YYYY-MM)의 상담을 검색 필터(상태/경로/키워드)와 함께 전체 조회. */
    @GetMapping(value = "counsel/list/calendar", params = "requestType=json", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getCounselListCalendarJson(
            HttpSession session, HttpServletRequest request, Criteria cri,
            @RequestParam(value = "ym", defaultValue = "") String ym,
            @RequestParam(value = "status", defaultValue = "all") String status,
            @RequestParam(value = "pathType", defaultValue = "all") String pathType,
            @RequestParam(value = "searchType", defaultValue = "") String searchType,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "end", defaultValue = "on") String end) {

        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("success", false, "redirect", loginRedirectPath(request));
        }

        // ym(YYYY-MM) → 해당 월의 1일~말일을 custom 날짜 범위로 사용
        java.time.YearMonth month;
        try {
            month = java.time.YearMonth.parse(ym);
        } catch (Exception e) {
            return Map.of("success", false, "message", "invalid ym");
        }
        String startDate = month.atDay(1).toString();
        String endDate = month.atEndOfMonth().toString();

        // 날짜는 보는 달로 고정, 빠른필터/페이지 제한 없이 그 달 전체 조회
        bindCriteria(cri, inst, 1, 100, "custom", startDate, endDate, status, pathType, searchType, keyword, end);
        cri.setQuickFilter("all");
        cri.setFetchAll(true);

        List<CounselData> cslist = cs.searchCounselData(cri);
        if (cslist == null)
            cslist = Collections.emptyList();
        postProcessDecryptAndMask(cslist, inst, cri.getSearchType(), cri.getKeyword());

        Set<String> hiddenListColumns = getHiddenListColumns();
        List<Map<String, Object>> orderItems = normalizeDynamicOrderItemComments(
                inst, filterListSettingItems(cs.getOrderItems(inst), hiddenListColumns));
        List<Map<String, Object>> rows = toRowMaps(cslist, orderItems, inst);

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("cslist", rows);
        return body;
    }

    @GetMapping(value = "counsel/list/reservations", params = "requestType=json", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getCounselReservationQueueJson(HttpSession session, HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("success", false, "redirect", loginRedirectPath(request));
        }

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("queueItems", listCounselReservationQueueItems(inst));
        return body;
    }

    @GetMapping({ "counsel/reservation", "/counsel/reservation" })
    public String counselReservationPage(
            @RequestParam(value = "status", defaultValue = "RESERVED") String status,
            @RequestParam(value = "reservationId", required = false) Long reservationId,
            @RequestParam(value = "message", required = false) String message,
            @RequestParam(value = "error", required = false) String error,
            Model model,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        Userdata info = ensureUserInfo(session, inst);
        String selectedStatus = normalizeReservationStatusParam(status, true);
        List<CounselReservation> reservations = cs.listCounselReservations(inst, selectedStatus, 500);
        List<CounselReservation> allReservations = cs.listCounselReservations(inst, "ALL", 2000);

        CounselReservation reservationForm = (reservationId != null && reservationId > 0)
                ? cs.getCounselReservationById(inst, reservationId)
                : null;
        if (reservationForm == null) {
            reservationForm = new CounselReservation();
            reservationForm.setStatus("RESERVED");
            reservationForm.setPriority(3);
            reservationForm.setReserved_at(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }

        model.addAttribute("info", info);
        model.addAttribute("inst", inst);
        model.addAttribute("endVar", "on");
        model.addAttribute("st", "");
        model.addAttribute("kw", "");
        model.addAttribute("selectedStatus", selectedStatus);
        model.addAttribute("reservations", reservations);
        model.addAttribute("reservationForm", reservationForm);
        model.addAttribute("reservationFormReservedAtInput", toDateTimeLocalValue(reservationForm.getReserved_at()));
        model.addAttribute("statusCounts", countReservationStatus(allReservations));
        model.addAttribute("message", message);
        model.addAttribute("error", error);
        return "csm/counsel/reservation";
    }

    @PostMapping({ "counsel/reservation/save", "/counsel/reservation/save" })
    public String saveCounselReservation(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam("patientName") String patientName,
            @RequestParam(value = "patientPhone", required = false) String patientPhone,
            @RequestParam(value = "guardianName", required = false) String guardianName,
            @RequestParam(value = "callSummary", required = false) String callSummary,
            @RequestParam(value = "priority", required = false, defaultValue = "3") Integer priority,
            @RequestParam(value = "reservedAt", required = false) String reservedAt,
            @RequestParam(value = "status", required = false, defaultValue = "RESERVED") String status,
            @RequestParam(value = "createdBy", required = false) String createdBy,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        try {
            CounselReservation reservation = new CounselReservation();
            reservation.setId(id);
            reservation.setPatient_name(patientName);
            reservation.setPatient_phone(patientPhone);
            reservation.setGuardian_name(guardianName);
            reservation.setCall_summary(callSummary);
            reservation.setPriority(priority);
            String normalizedReservedAt = safeString(reservedAt).trim();
            if (normalizedReservedAt.isEmpty() && (id == null || id <= 0)) {
                normalizedReservedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
            reservation.setReserved_at(normalizedReservedAt);
            reservation.setStatus(normalizeReservationStatusParam(status, false));
            // 폼에서 접수자 이름을 직접 입력한 경우 우선 사용, 없으면 세션 사용자
            String actor = (createdBy != null && !createdBy.trim().isEmpty())
                    ? createdBy.trim()
                    : resolveReservationActor(inst, session);
            reservation.setCreated_by(actor);

            long savedId = cs.saveCounselReservation(inst, reservation);
            redirectAttributes.addAttribute("status", normalizeReservationStatusParam(status, true));
            redirectAttributes.addAttribute("reservationId", savedId);
            redirectAttributes.addAttribute("message", "상담 접수가 저장되었습니다.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addAttribute("status", normalizeReservationStatusParam(status, true));
            redirectAttributes.addAttribute("reservationId", id);
            redirectAttributes.addAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.warn("[reservation] save fail inst={}, err={}", inst, e.toString());
            redirectAttributes.addAttribute("status", normalizeReservationStatusParam(status, true));
            redirectAttributes.addAttribute("reservationId", id);
            redirectAttributes.addAttribute("error", "상담 접수 저장 중 오류가 발생했습니다.");
        }
        return "redirect:/counsel/reservation";
    }

    @PostMapping({ "counsel/reservation/status", "/counsel/reservation/status" })
    public String updateCounselReservationStatus(
            @RequestParam("reservationId") Long reservationId,
            @RequestParam("status") String status,
            @RequestParam(value = "viewStatus", defaultValue = "RESERVED") String viewStatus,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        try {
            cs.updateCounselReservationStatus(inst, reservationId, status, resolveReservationActor(inst, session));
            redirectAttributes.addAttribute("message", "접수 상태가 변경되었습니다.");
        } catch (Exception e) {
            log.warn("[reservation] status update fail inst={}, reservationId={}, err={}", inst, reservationId, e.toString());
            redirectAttributes.addAttribute("error", "접수 상태 변경 중 오류가 발생했습니다.");
        }
        redirectAttributes.addAttribute("status", normalizeReservationStatusParam(viewStatus, true));
        return "redirect:/counsel/reservation";
    }

    @GetMapping({ "notice", "/notice" })
    public String institutionNoticePage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        if (isCoreInst(inst)) {
            return "redirect:/core/notice";
        }

        Userdata info = ensureUserInfo(session, inst);
        String userId = resolveNoticeUserId(session);
        List<Map<String, Object>> notices = cs.listInstitutionNotices(inst, userId, 500);
        int unreadCount = cs.countInstitutionUnreadNotices(inst, userId);

        model.addAttribute("info", info);
        model.addAttribute("inst", inst);
        model.addAttribute("endVar", "on");
        model.addAttribute("st", "");
        model.addAttribute("kw", "");
        model.addAttribute("notices", notices);
        model.addAttribute("unreadCount", unreadCount);
        model.addAttribute("noticeCount", notices.size());
        return "csm/notice/list";
    }

    @PostMapping({ "notice/read/{noticeId}", "/notice/read/{noticeId}" })
    @ResponseBody
    public ResponseEntity<?> markInstitutionNoticeRead(
            @PathVariable("noticeId") long noticeId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }
        if (isCoreInst(inst)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "권한 없음"));
        }
        String userId = resolveNoticeUserId(session);
        if (userId.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "사용자 정보를 확인할 수 없습니다."));
        }
        Integer userIdx = resolveNoticeUserIdx(session);
        int updated = cs.markInstitutionNoticeRead(inst, userId, userIdx, noticeId);
        int unreadCount = cs.countInstitutionUnreadNotices(inst, userId);
        return ResponseEntity.ok(Map.of(
                "result", "1",
                "updated", updated,
                "unreadCount", unreadCount));
    }

    @GetMapping({ "notice/popup/next", "/notice/popup/next" })
    @ResponseBody
    public ResponseEntity<?> institutionNoticePopupNext(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("result", "0", "message", "세션이 만료되었습니다."));
        }
        if (isCoreInst(inst)) {
            Map<String, Object> coreResponse = new HashMap<>();
            coreResponse.put("result", "0");
            coreResponse.put("notice", null);
            coreResponse.put("unreadCount", 0);
            return ResponseEntity.ok(coreResponse);
        }
        String userId = resolveNoticeUserId(session);
        if (userId.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("result", "0", "message", "사용자 정보를 확인할 수 없습니다."));
        }

        List<Map<String, Object>> notices = Optional
                .ofNullable(cs.listInstitutionNotices(inst, userId, 300))
                .orElse(Collections.emptyList());
        Map<String, Object> popupNotice = null;
        for (Map<String, Object> notice : notices) {
            if (notice == null) {
                continue;
            }
            String popupYn = notice.get("popup_yn") == null ? "" : String.valueOf(notice.get("popup_yn")).trim();
            String readYn = notice.get("read_yn") == null ? "" : String.valueOf(notice.get("read_yn")).trim();
            if ("Y".equalsIgnoreCase(popupYn) && !"Y".equalsIgnoreCase(readYn)) {
                popupNotice = notice;
                break;
            }
        }
        int unreadCount = cs.countInstitutionUnreadNotices(inst, userId);
        Map<String, Object> response = new HashMap<>();
        response.put("result", popupNotice == null ? "0" : "1");
        response.put("notice", popupNotice);
        response.put("unreadCount", unreadCount);
        return ResponseEntity.ok(response);
    }

    @GetMapping({ "setting", "/setting", "setting/", "/setting/" })
    public String settingPage(
            Model model,
            HttpSession session,
            @RequestParam(value = "end", defaultValue = "on") String end,
            @RequestParam(value = "searchType", defaultValue = "") String searchType,
            @RequestParam(value = "keyword", defaultValue = "") String keyword) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        Userdata userinfo = ensureUserInfo(session, inst);
        model.addAttribute("info", userinfo);
        model.addAttribute("endVar", end);
        model.addAttribute("st", searchType);
        model.addAttribute("kw", keyword);
        Map<String, Object> categoryDataMap = cs.getCategoryData(inst);
        model.addAttribute("categoryData", categoryDataMap.get("categoryData"));
        model.addAttribute("fieldTypeMapping", categoryDataMap.get("fieldTypeMapping"));
        model.addAttribute("fieldOptionsMapping", categoryDataMap.get("fieldOptionsMapping"));
        return "csm/setting/setting";
    }

    @GetMapping({ "setting/templates", "/setting/templates" })
    @ResponseBody
    public ResponseEntity<?> settingTemplates(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }

        List<Map<String, Object>> rows = Optional.ofNullable(cs.coreTemplateSelect())
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .filter(row -> !"Y".equalsIgnoreCase(Objects.toString(row.get("del_yn"), "N")))
                .map(row -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    out.put("idx", parseIntSafely(row.get("idx"), 0));
                    out.put("name", readAsString(row, "name"));
                    out.put("description", readAsString(row, "description"));
                    return out;
                })
                .filter(row -> parseIntSafely(row.get("idx"), 0) > 0)
                .collect(Collectors.toList());

        return ResponseEntity.ok(rows);
    }

    @GetMapping({ "setting/getTemplate/{templateIdx}", "/setting/getTemplate/{templateIdx}" })
    @ResponseBody
    public ResponseEntity<?> settingGetTemplate(HttpSession session, @PathVariable int templateIdx) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }
        if (templateIdx <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "templateIdx가 올바르지 않습니다."));
        }

        List<Map<String, Object>> mainCategories = Optional.ofNullable(cs.coreTemplateMainSelect(templateIdx))
                .orElse(Collections.emptyList());

        Map<String, List<Map<String, Object>>> subCategoryMap = new LinkedHashMap<>();
        Map<String, List<Map<String, Object>>> optionMap = new LinkedHashMap<>();
        Map<String, String> fieldTypeMapping = new LinkedHashMap<>();
        Map<String, List<Map<String, Object>>> fieldOptionsMapping = new LinkedHashMap<>();

        for (Map<String, Object> main : mainCategories) {
            if (main == null) {
                continue;
            }
            int mainIdx = parseIntSafely(main.get("idx"), 0);
            if (mainIdx <= 0) {
                continue;
            }

            List<Map<String, Object>> subCategories = Optional.ofNullable(cs.coreTemplateSubSelect(mainIdx))
                    .orElse(Collections.emptyList());
            subCategoryMap.put(String.valueOf(mainIdx), subCategories);

            for (Map<String, Object> sub : subCategories) {
                if (sub == null) {
                    continue;
                }
                int subIdx = parseIntSafely(sub.get("idx"), 0);
                if (subIdx <= 0) {
                    continue;
                }

                int chk = parseIntSafely(sub.get("sub_col_02"), 0);
                int rad = parseIntSafely(sub.get("sub_col_03"), 0);
                int txt = parseIntSafely(sub.get("sub_col_04"), 0);
                int sel = parseIntSafely(sub.get("sub_col_05"), 0);
                String fieldKey = "field_" + mainIdx + "_" + subIdx;

                fieldTypeMapping.put(fieldKey, resolveTemplateFieldType(chk, rad, txt, sel));

                List<Map<String, Object>> options = Optional.ofNullable(cs.coreTemplateOptionSelect(subIdx))
                        .orElse(Collections.emptyList());
                optionMap.put(String.valueOf(subIdx), options);
                fieldOptionsMapping.put(fieldKey, options);
            }
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("mainCategories", mainCategories);
        response.put("subCategoryMap", subCategoryMap);
        response.put("optionMap", optionMap);
        response.put("fieldTypeMapping", fieldTypeMapping);
        response.put("fieldOptionsMapping", fieldOptionsMapping);
        return ResponseEntity.ok(response);
    }

    @PostMapping({ "setting/postTemplate/{templateIdx}", "/setting/postTemplate/{templateIdx}" })
    @ResponseBody
    public ResponseEntity<?> settingPostTemplate(HttpSession session, @PathVariable int templateIdx) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }
        if (templateIdx <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "templateIdx가 올바르지 않습니다."));
        }

        List<Map<String, Object>> mainCategories = Optional.ofNullable(cs.coreTemplateMainSelect(templateIdx))
                .orElse(Collections.emptyList());
        if (mainCategories.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "적용할 템플릿 데이터가 없습니다."));
        }

        try {
            List<Category1> existingMain = Optional.ofNullable(cs.selectCategory1(inst)).orElse(Collections.emptyList());
            for (Category1 c1 : existingMain) {
                if (c1 == null || c1.getCc_col_01() <= 0) {
                    continue;
                }
                cs.deleteCategory(inst, "parent", c1.getCc_col_01());
            }

            for (Map<String, Object> main : mainCategories) {
                if (main == null) {
                    continue;
                }
                int templateMainIdx = parseIntSafely(main.get("idx"), 0);
                String mainName = readAsString(main, "main_col_01").trim();
                if (templateMainIdx <= 0 || mainName.isBlank()) {
                    continue;
                }

                Category1 insertedMain = cs.insertCategory1(inst, mainName);
                int insertedMainIdx = insertedMain.getCc_col_01();
                if (insertedMainIdx <= 0) {
                    continue;
                }

                List<Map<String, Object>> subCategories = Optional.ofNullable(cs.coreTemplateSubSelect(templateMainIdx))
                        .orElse(Collections.emptyList());

                for (Map<String, Object> sub : subCategories) {
                    if (sub == null) {
                        continue;
                    }
                    int templateSubIdx = parseIntSafely(sub.get("idx"), 0);
                    String subName = readAsString(sub, "sub_col_01").trim();
                    int chk = parseIntSafely(sub.get("sub_col_02"), 0);
                    int rad = parseIntSafely(sub.get("sub_col_03"), 0);
                    int txt = parseIntSafely(sub.get("sub_col_04"), 0);
                    int sel = parseIntSafely(sub.get("sub_col_05"), 0);

                    if (templateSubIdx <= 0 || subName.isBlank()) {
                        continue;
                    }

                    Category2 insertedSub = cs.insertCategory2(inst, insertedMainIdx, subName, chk, rad, txt, sel);
                    if (insertedSub == null || insertedSub.getCc_col_01() <= 0 || sel != 1) {
                        continue;
                    }

                    List<String> options = Optional.ofNullable(cs.coreTemplateOptionSelect(templateSubIdx))
                            .orElse(Collections.emptyList())
                            .stream()
                            .map(opt -> Objects.toString(opt.get("option_col_01"), "").trim())
                            .filter(v -> !v.isBlank())
                            .collect(Collectors.toList());
                    if (!options.isEmpty()) {
                        cs.insertCategory3(inst, insertedSub.getCc_col_01(), subName, options);
                    }
                }
            }
            return ResponseEntity.ok(Map.of("result", "1"));
        } catch (Exception e) {
            log.error("[setting/postTemplate] fail inst={}, templateIdx={}", inst, templateIdx, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("result", "0", "message", "템플릿 적용 중 오류가 발생했습니다."));
        }
    }

    @GetMapping({ "setting/TemplatePreview", "/setting/TemplatePreview", "setting/templatePreview",
            "/setting/templatePreview" })
    @ResponseBody
    public ResponseEntity<?> settingTemplatePreview(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "세션이 만료되었습니다."));
        }
        Map<String, Object> categoryDataMap = cs.getCategoryData(inst);
        return ResponseEntity.ok(Map.of(
                "categoryData", categoryDataMap.get("categoryData"),
                "fieldTypeMapping", categoryDataMap.get("fieldTypeMapping"),
                "fieldOptionsMapping", categoryDataMap.get("fieldOptionsMapping")));
    }

    private String resolveTemplateFieldType(int chk, int rad, int txt, int sel) {
        boolean hasChk = chk == 1;
        boolean hasRad = rad == 1;
        boolean hasTxt = txt == 1;
        boolean hasSel = sel == 1;

        if (hasChk && !hasRad && !hasTxt && !hasSel)
            return "checkbox_only";
        if (hasRad && !hasChk && !hasTxt && !hasSel)
            return "radio_only";
        if (hasSel && !hasChk && !hasRad && !hasTxt)
            return "select_only";
        if (hasTxt && !hasChk && !hasRad && !hasSel)
            return "text_only";
        if (hasChk && hasTxt && !hasRad && !hasSel)
            return "checkbox_text";
        if (hasChk && hasSel && !hasRad && !hasTxt)
            return "checkbox_select";
        if (hasRad && hasTxt && !hasChk && !hasSel)
            return "radio_text";
        if (hasRad && hasSel && !hasChk && !hasTxt)
            return "radio_select";
        if (hasChk && hasTxt && hasSel && !hasRad)
            return "checkbox_select_text";
        if (hasRad && hasTxt && hasSel && !hasChk)
            return "radio_select_text";
        return "unknown";
    }

    @GetMapping({ "statistics", "/statistics", "statistics/", "/statistics/" })
    @PreAuthorize("hasAuthority('STATS:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public String statisticsPage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        Userdata userinfo = ensureUserInfo(session, inst);
        model.addAttribute("info", userinfo);
        model.addAttribute("endVar", "on");
        model.addAttribute("st", "");
        model.addAttribute("kw", "");
        LocalDate now = LocalDate.now();
        boolean hasData = false;
        int firstYear = now.getYear();
        int firstMonth = now.getMonthValue();
        int lastYear = now.getYear();
        int lastMonth = now.getMonthValue();
        Map<String, Integer> monthlyCounts = new LinkedHashMap<>();
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("inst", inst);
            for (Map<String, Object> row : Optional.ofNullable(cs.getCounselMonthlyCounts(params))
                    .orElse(List.of())) {
                String month = safeObjectString(row.get("month"));
                if (month.isBlank()) {
                    continue;
                }
                Object cnt = row.get("cnt");
                monthlyCounts.put(month, cnt instanceof Number n ? n.intValue() : 0);
            }
            Map<String, Object> dateRange = cs.getCounselDateRange(params);
            if (dateRange != null) {
                java.sql.Date firstDateRaw = (java.sql.Date) dateRange.get("first_date");
                java.sql.Date lastDateRaw = (java.sql.Date) dateRange.get("last_date");
                if (firstDateRaw != null && lastDateRaw != null) {
                    LocalDate firstDate = firstDateRaw.toLocalDate();
                    LocalDate lastDate = lastDateRaw.toLocalDate();
                    firstYear = firstDate.getYear();
                    firstMonth = firstDate.getMonthValue();
                    lastYear = lastDate.getYear();
                    lastMonth = lastDate.getMonthValue();
                    hasData = true;
                }
            }
        } catch (Exception e) {
            log.warn("statisticsPage dateRange load failed", e);
        }
        model.addAttribute("hasData", hasData);
        model.addAttribute("firstYear", firstYear);
        model.addAttribute("firstMonth", firstMonth);
        model.addAttribute("lastYear", lastYear);
        model.addAttribute("lastMonth", lastMonth);
        model.addAttribute("monthlyCountsJson", writeJsonOrEmptyObject(monthlyCounts));
        return "design/consultation-stats";
    }

    @ResponseBody
    @RequestMapping("statistics1")
    public ResponseEntity<?> getMonthlyStatistics(
            @RequestParam("year") int year,
            @RequestParam("month") int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.getMonthlyCounselStatistics(params));
        } catch (Exception e) {
            log.error("statistics1 error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("상담 통계 조회 실패");
        }
    }

    @ResponseBody
    @GetMapping("statisticsType")
    public ResponseEntity<?> getTypeStatistics(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.getTypeStatistics(params));
        } catch (Exception e) {
            log.error("statisticsType error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("상담형태 통계 조회 실패");
        }
    }

    @ResponseBody
    @GetMapping("statisticsAdmissionSuccess")
    public ResponseEntity<?> getAdmissionSuccessStats(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.selectAdmissionSuccessStats(params));
        } catch (Exception e) {
            log.error("statisticsAdmissionSuccess error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("입원연계 성공 통계 조회 실패");
        }
    }

    @ResponseBody
    @GetMapping("statisticsByAdmissionType")
    public ResponseEntity<?> statisticsByAdmissionType(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.selectAdmissionTypeStats(params));
        } catch (Exception e) {
            log.error("statisticsByAdmissionType error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("상담연계유형 통계 조회 실패");
        }
    }

    @ResponseBody
    @GetMapping("statisticsByAdmissionTypeSuccess")
    public ResponseEntity<?> statisticsByAdmissionTypeSuccess(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.selectAdmissionTypeSuccessStats(params));
        } catch (Exception e) {
            log.error("statisticsByAdmissionTypeSuccess error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("입원연계 성공유형 통계 조회 실패");
        }
    }

    @ResponseBody
    @GetMapping("statisticsByCurrentLocation")
    public ResponseEntity<?> statisticsByCurrentLocation(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.getCurrentLocationStats(params));
        } catch (Exception e) {
            log.error("statisticsByCurrentLocation error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("현재 계신곳 통계 조회 실패");
        }
    }

    @ResponseBody
    @GetMapping("statisticsByCurrentLocationSuccess")
    public ResponseEntity<?> statisticsByCurrentLocationSuccess(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.getCurrentLocationSuccessStats(params));
        } catch (Exception e) {
            log.error("statisticsByCurrentLocationSuccess error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("현재 계신곳 입원연계 성공 통계 조회 실패");
        }
    }

    @ResponseBody
    @GetMapping("statisticsNonAdmissionReason")
    public ResponseEntity<?> statisticsNonAdmissionReason(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);
            return ResponseEntity.ok(cs.getNonAdmissionReasonStats(params));
        } catch (Exception e) {
            log.error("statisticsNonAdmissionReason error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("미입원사유 통계 조회 실패");
        }
    }

    @GetMapping(value = { "statistics/export", "/statistics/export" })
    public ResponseEntity<?> exportStatisticsExcel(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(value = "counselor", defaultValue = "") String counselor,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }

        String instname = (String) session.getAttribute("instname");
        if ((instname == null || instname.isBlank()) && session.getAttribute("userInfo") instanceof Userdata info) {
            instname = info.getUs_col_05();
        }

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Map<String, Object> params = new HashMap<>();
            params.put("year", year);
            params.put("month", month);
            params.put("counselor", counselor);
            params.put("inst", inst);

            writeStatisticsMetaSheet(workbook, year, month, counselor, instname);
            writeMapSheet(
                    workbook,
                    "1_상담자별월별",
                    cs.getMonthlyCounselStatistics(params),
                    List.of("month", "counselor", "count"),
                    Map.of("month", "월", "counselor", "상담자", "count", "건수"));
            writeMapSheet(
                    workbook,
                    "1-1_상담형태별월별",
                    cs.getTypeStatistics(params),
                    List.of("month", "method", "count"),
                    Map.of("month", "월", "method", "상담형태", "count", "건수"));
            writeMapSheet(
                    workbook,
                    "2_입원연계성공월별",
                    cs.selectAdmissionSuccessStats(params),
                    List.of("month", "counselor", "count"),
                    Map.of("month", "월", "counselor", "상담자", "count", "건수"));
            writeMapSheet(
                    workbook,
                    "3_상담유입경로월별",
                    cs.selectAdmissionTypeStats(params),
                    List.of("month", "type", "counselor", "count"),
                    Map.of("month", "월", "type", "상담유입경로", "counselor", "상담자", "count", "건수"));
            writeMapSheet(
                    workbook,
                    "3-1_상담유입경로성공월별",
                    cs.selectAdmissionTypeSuccessStats(params),
                    List.of("month", "type", "counselor", "count"),
                    Map.of("month", "월", "type", "상담유입경로", "counselor", "상담자", "count", "건수"));
            writeMapSheet(
                    workbook,
                    "4_현재계신곳월별",
                    cs.getCurrentLocationStats(params),
                    List.of("month", "type", "counselor", "count"),
                    Map.of("month", "월", "type", "현재계신곳", "counselor", "상담자", "count", "건수"));
            writeMapSheet(
                    workbook,
                    "4-1_현재계신곳성공월별",
                    cs.getCurrentLocationSuccessStats(params),
                    List.of("month", "type", "counselor", "count"),
                    Map.of("month", "월", "type", "현재계신곳", "counselor", "상담자", "count", "건수"));
            writeMapSheet(
                    workbook,
                    "5_미입원사유월별",
                    cs.getNonAdmissionReasonStats(params),
                    List.of("month", "type", "count"),
                    Map.of("month", "월", "type", "미입원사유", "count", "건수"));

            workbook.write(out);
            String counselorPart = (counselor == null || counselor.isBlank()) ? "전체" : counselor;
            String fileName = String.format("statistics_%d-%02d_%s.xlsx", year, month, counselorPart);
            String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                    .contentType(
                            MediaType.parseMediaType(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception e) {
            log.error("statistics/export error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("통계 엑셀 다운로드 실패");
        }
    }

    private void writeStatisticsMetaSheet(
            Workbook workbook,
            int year,
            int month,
            String counselor,
            String instname) {
        Sheet sheet = workbook.createSheet("조회조건");
        Row head = sheet.createRow(0);
        head.createCell(0).setCellValue("항목");
        head.createCell(1).setCellValue("값");

        Row r1 = sheet.createRow(1);
        r1.createCell(0).setCellValue("기관");
        r1.createCell(1).setCellValue(instname == null ? "" : instname);

        Row r2 = sheet.createRow(2);
        r2.createCell(0).setCellValue("기준년월");
        r2.createCell(1).setCellValue(String.format("%d-%02d", year, month));

        Row r3 = sheet.createRow(3);
        r3.createCell(0).setCellValue("상담자");
        r3.createCell(1).setCellValue((counselor == null || counselor.isBlank()) ? "전체" : counselor);

        Row r4 = sheet.createRow(4);
        r4.createCell(0).setCellValue("다운로드시각");
        r4.createCell(1).setCellValue(LocalDateTime.now().toString());

        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    private void writeMapSheet(
            Workbook workbook,
            String sheetName,
            List<Map<String, Object>> rows,
            List<String> columnOrder,
            Map<String, String> headers) throws IOException {
        String safeSheetName = sheetName.length() > 31 ? sheetName.substring(0, 31) : sheetName;
        Sheet sheet = workbook.createSheet(safeSheetName);

        CellStyle headerStyle = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);

        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < columnOrder.size(); i++) {
            String key = columnOrder.get(i);
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers.getOrDefault(key, key));
            cell.setCellStyle(headerStyle);
        }

        List<Map<String, Object>> safeRows = rows == null ? Collections.emptyList() : rows;
        for (int r = 0; r < safeRows.size(); r++) {
            Map<String, Object> rowData = safeRows.get(r);
            Row row = sheet.createRow(r + 1);
            for (int c = 0; c < columnOrder.size(); c++) {
                Object value = rowData.get(columnOrder.get(c));
                Cell cell = row.createCell(c);
                if (value == null) {
                    cell.setCellValue("");
                } else if (value instanceof Number n) {
                    cell.setCellValue(n.doubleValue());
                } else {
                    cell.setCellValue(String.valueOf(value));
                }
            }
        }

        for (int i = 0; i < columnOrder.size(); i++) {
            sheet.autoSizeColumn(i);
        }
    }

    @GetMapping(value = { "smsSetting", "/smsSetting", "smsSetting/", "/smsSetting/" }, params = "!requestType")
    public String smsSettingPage(
            Model model,
            HttpSession session,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "10") int perPageNum,
            @RequestParam(value = "comment", defaultValue = "") String comment,
            @RequestParam(value = "end", defaultValue = "on") String end,
            @RequestParam(value = "searchType", defaultValue = "") String searchType,
            @RequestParam(value = "keyword", defaultValue = "") String keyword) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        Userdata userinfo = ensureUserInfo(session, inst);
        model.addAttribute("info", userinfo);
        model.addAttribute("page", page);
        model.addAttribute("perPageNum", perPageNum);
        model.addAttribute("comment", comment);
        model.addAttribute("endVar", end);
        model.addAttribute("st", searchType);
        model.addAttribute("kw", keyword);
        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setPage(page);
        cri.setPerPageNum(perPageNum);
        cri.setKeyword(comment);
        model.addAttribute("smsTemplates", ss.SelectTemplate(cri));
        return "csm/sms/smssetting";
    }

    @GetMapping(value = { "smsSetting",
            "/smsSetting" }, params = "requestType=json", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> smsSettingJson(
            HttpServletRequest request,
            HttpSession session,
            @RequestParam(value = "comment", defaultValue = "") String comment,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "10") int perPageNum) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("success", false, "redirect", loginRedirectPath(request));
        }

        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setKeyword(comment);
        cri.setPage(page);
        cri.setPerPageNum(perPageNum);

        int total = ss.SelectTemplateCnt(cri);
        List<SmsTemplate> smsTemplates = ss.SelectTemplate(cri);
        boolean hasMore = (page * perPageNum) < total;

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("smsTemplates", smsTemplates != null ? smsTemplates : Collections.emptyList());
        response.put("hasMore", hasMore);
        return response;
    }

    @PostMapping("smsInsert")
    @ResponseBody
    public Map<String, Object> smsInsert(HttpSession session, @RequestBody SmsTemplate payload) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "message", "세션 만료");
        }
        payload.setInst(inst);
        int result = ss.smsInsert(payload);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("smsUpdate")
    @ResponseBody
    public Map<String, Object> smsUpdate(HttpSession session, @RequestBody SmsTemplate payload) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "message", "세션 만료");
        }
        payload.setInst(inst);
        int result = ss.smsUpdate(payload);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("smsDelete")
    @ResponseBody
    public Map<String, Object> smsDelete(HttpSession session, @RequestParam("id") int id) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "message", "세션 만료");
        }
        int result = ss.smsDelete(inst, id);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @GetMapping(value = { "cardsetting", "/cardsetting" }, params = "!requestType", produces = "text/html")
    public String cardSettingPage(
            Model model,
            HttpSession session,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "10") int perPageNum,
            @RequestParam(value = "comment", defaultValue = "") String comment) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        Userdata userinfo = ensureUserInfo(session, inst);
        model.addAttribute("info", userinfo);
        model.addAttribute("page", page);
        model.addAttribute("perPageNum", perPageNum);
        model.addAttribute("comment", comment);
        model.addAttribute("endVar", "on");
        model.addAttribute("st", "");
        model.addAttribute("kw", "");

        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setPage(page);
        cri.setPerPageNum(perPageNum);
        cri.setKeyword(comment);
        model.addAttribute("card", cs.SelectCardSearch(cri));
        return "csm/sms/cardsetting";
    }

    @GetMapping(value = { "cardsetting",
            "/cardsetting" }, params = "requestType=json", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> cardSettingJson(
            HttpServletRequest request,
            HttpSession session,
            @RequestParam(value = "comment", defaultValue = "") String comment,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "10") int perPageNum) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("success", false, "redirect", loginRedirectPath(request));
        }

        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setKeyword(comment);
        cri.setPage(page);
        cri.setPerPageNum(perPageNum);

        int total = cs.cardCnt(cri);
        List<Card> cards = cs.SelectCardSearch(cri);
        boolean hasMore = (page * perPageNum) < total;

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("card", cards != null ? cards : Collections.emptyList());
        response.put("hasMore", hasMore);
        return response;
    }

    @PostMapping("InsertCard")
    @ResponseBody
    public Map<String, Object> insertCard(HttpSession session, @RequestBody Card card) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "message", "세션 만료");
        }
        card.setInst(inst);
        int result = cs.InsertCard(card);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("UpdateCard")
    @ResponseBody
    public Map<String, Object> updateCard(HttpSession session, @RequestBody Card card) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "message", "세션 만료");
        }
        card.setInst(inst);
        int result = cs.UpdateCard(card);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @PostMapping("DeleteCard")
    @ResponseBody
    public Map<String, Object> deleteCard(HttpSession session, @RequestBody Card card) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "message", "세션 만료");
        }
        card.setInst(inst);
        int result = cs.DeleteCard(card);
        return Map.of("result", result > 0 ? "1" : "0");
    }

    @GetMapping(value = { "smslog", "/smslog", "smslog/", "/smslog/" }, params = "!requestType", produces = "text/html")
    public String smsLogPage(
            Model model,
            HttpSession session,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "10") int perPageNum,
            @RequestParam(value = "fail", defaultValue = "") String fail) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setKeyword(keyword);
        cri.setPage(page);
        cri.setPerPageNum(perPageNum);
        cri.setFail(fail);

        int smsCnt = ss.smsCnt(cri);
        List<Map<String, Object>> smsHistory = ss.selectTransmissionHistory(cri);
        Paging pageMaker = new Paging();
        pageMaker.setCri(cri);
        pageMaker.setTotalCount(smsCnt);

        Userdata userinfo = ensureUserInfo(session, inst);
        model.addAttribute("info", userinfo);
        model.addAttribute("endVar", "on");
        model.addAttribute("st", "");
        model.addAttribute("kw", "");
        model.addAttribute("cri", cri);
        model.addAttribute("cnt", smsCnt);
        model.addAttribute("pageMaker", pageMaker);
        model.addAttribute("keyword", keyword);
        model.addAttribute("page", page);
        model.addAttribute("perPageNum", perPageNum);
        model.addAttribute("smsHistory", smsHistory);
        return "csm/sms/smslog";
    }

    @GetMapping(value = { "smslog",
            "/smslog" }, params = "requestType=json", produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> smsLogJson(
            HttpServletRequest request,
            HttpSession session,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "10") int perPageNum,
            @RequestParam(value = "fail", defaultValue = "") String fail) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("success", false, "redirect", loginRedirectPath(request));
        }

        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setKeyword(keyword);
        cri.setPage(page);
        cri.setPerPageNum(perPageNum);
        cri.setFail(fail);
        int smsCnt = ss.smsCnt(cri);
        List<Map<String, Object>> smsHistory = ss.selectTransmissionHistory(cri);
        boolean hasMore = (page * perPageNum) < smsCnt;

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("smsHistory", smsHistory);
        response.put("hasMore", hasMore);
        return response;
    }

    /**
     * 상담 화면 문자 전송 이력 조회(API)
     * 프론트(new.js)에서 POST /sms/log 호출을 사용
     */
    @PostMapping(value = {
            "sms/log", "/sms/log",
            "counsel/sms/log", "/counsel/sms/log"
    }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public List<Map<String, Object>> smsLogForCounsel(
            HttpSession session,
            @RequestBody(required = false) Map<String, Object> payload) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Collections.emptyList();
        }
        @SuppressWarnings("unchecked")
        List<String> toPhones = payload != null && payload.get("to_phone") instanceof List
                ? ((List<Object>) payload.get("to_phone")).stream()
                        .filter(Objects::nonNull)
                        .map(String::valueOf)
                        .filter(s -> !s.isBlank())
                        .toList()
                : Collections.emptyList();

        log.info("[sms/log] inst={}, toPhones.size={}", inst, toPhones.size());
        if (toPhones.isEmpty()) {
            return Collections.emptyList();
        }
        return Optional.ofNullable(ss.getSmsLogs(inst, toPhones)).orElseGet(Collections::emptyList);
    }

    /**
     * 상담 화면 문자 전송 API
     * 서버 설정 기반 Bizppurio 전송 후 transmission_history에 결과를 기록한다.
     */
    @PostMapping(value = {
            "api/external/sendSMS", "/api/external/sendSMS",
            "counsel/api/external/sendSMS", "/counsel/api/external/sendSMS"
    }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> relaySendSms(
            HttpSession session,
            @RequestBody(required = false) Map<String, Object> payload) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "description", "fail",
                            "message", "세션이 만료되었습니다."));
        }
        // 배치 API(/api/counsel/sms/batch)로 이관 완료된 레거시 경로.
        // 이 로그가 2주간 나오지 않으면 메서드째 제거 가능하다. 검색 키: [api/external/sendSMS][deprecated]
        log.warn("[api/external/sendSMS][deprecated] legacy send path called. inst={}", inst);
        if (payload == null || payload.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "description", "fail",
                    "message", "요청 payload가 비어 있습니다."));
        }

        String type = Optional.ofNullable(payload.get("type")).map(String::valueOf).orElse("sms")
                .toLowerCase(Locale.ROOT);
        String from = Optional.ofNullable(payload.get("from")).map(String::valueOf).orElse("");
        String to = Optional.ofNullable(payload.get("to")).map(String::valueOf).orElse("");
        String requestRefkey = buildSmsRefkey(inst);
        payload.put("refkey", requestRefkey);

        String message = "";
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> content = payload.get("content") instanceof Map
                    ? (Map<String, Object>) payload.get("content")
                    : Map.of();
            @SuppressWarnings("unchecked")
            Map<String, Object> typed = content.get(type) instanceof Map ? (Map<String, Object>) content.get(type)
                    : Map.of();
            message = Optional.ofNullable(typed.get("message")).map(String::valueOf).orElse("");
        } catch (Exception ignore) {
            message = "";
        }

        try {
            LocalDateTime reserveTime = resolveSmsReserveTime(payload.get("sendtime"));
            Map<String, Object> resp = externalSmsGatewayService.send(payload);
            String desc = Optional.ofNullable(resp.get("description")).map(String::valueOf).orElse("");
            boolean success = "success".equalsIgnoreCase(desc);

            ss.insertTransmissionHistory(
                    inst,
                    message,
                    from,
                    to,
                    success ? "SUCCESS" : "FAILURE",
                    String.valueOf(resp.getOrDefault("_raw", resp.toString())),
                    requestRefkey,
                    type,
                    reserveTime);

            HttpStatus status = success ? HttpStatus.OK : HttpStatus.BAD_GATEWAY;
            return ResponseEntity.status(status).body(resp);
        } catch (Exception e) {
            log.error("[api/external/sendSMS] send fail inst={}, to={}", inst, to, e);
            try {
                ss.insertTransmissionHistory(
                        inst,
                        message,
                        from,
                        to,
                        "FAILURE",
                        e.getMessage(),
                        requestRefkey,
                        type,
                        resolveSmsReserveTime(payload.get("sendtime")));
            } catch (Exception historyEx) {
                log.error("[api/external/sendSMS] history insert fail inst={}", inst, historyEx);
            }
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                    "description", "fail",
                    "message", "문자 전송 중 오류 발생: " + e.getMessage()));
        }
    }

    @PostMapping(value = { "sms/phrase/save", "/sms/phrase/save" }, produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<String> saveSmsPhrase(HttpSession session, @RequestBody Map<String, String> body) {
        String inst = ensureInst(session);
        if (inst == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        String title    = body.getOrDefault("title", "").trim();
        String template = body.getOrDefault("body",  "").trim();
        if (title.isEmpty())    return ResponseEntity.badRequest().body("제목을 입력해주세요.");
        if (template.isEmpty()) return ResponseEntity.badRequest().body("내용을 입력해주세요.");
        ss.saveTemplate(inst, title, template);
        return ResponseEntity.ok("상용구가 저장되었습니다.");
    }

    @PutMapping(value = { "sms/phrase/{id}", "/sms/phrase/{id}" }, produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<String> updateSmsPhrase(HttpSession session,
            @PathVariable("id") int id, @RequestBody Map<String, String> body) {
        String inst = ensureInst(session);
        if (inst == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        String title    = body.getOrDefault("title", "").trim();
        String template = body.getOrDefault("body",  "").trim();
        if (title.isEmpty())    return ResponseEntity.badRequest().body("제목을 입력해주세요.");
        if (template.isEmpty()) return ResponseEntity.badRequest().body("내용을 입력해주세요.");
        int updated = ss.updateTemplate(inst, id, title, template);
        return updated > 0 ? ResponseEntity.ok("상용구가 수정되었습니다.")
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body("상용구를 찾을 수 없습니다.");
    }

    @DeleteMapping(value = { "sms/phrase/{id}", "/sms/phrase/{id}" }, produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<String> deleteSmsPhrase(HttpSession session, @PathVariable("id") int id) {
        String inst = ensureInst(session);
        if (inst == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        int deleted = ss.deleteTemplate(inst, id);
        return deleted > 0 ? ResponseEntity.ok("상용구가 삭제되었습니다.")
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body("상용구를 찾을 수 없습니다.");
    }

    @PostMapping(value = { "sms/template/save", "/sms/template/save" }, produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<String> saveTemplate(HttpSession session, @RequestBody SmsTemplate request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("템플릿 제목을 입력해주세요.");
        }
        if (request.getTemplate() == null || request.getTemplate().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("템플릿 내용을 입력해주세요.");
        }
        ss.saveTemplate(inst, request.getTitle(), request.getTemplate());
        return ResponseEntity.ok("상용구가 저장되었습니다.");
    }

    @PutMapping(value = { "sms/template/{id}", "/sms/template/{id}" }, produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<String> updateTemplate(HttpSession session,
            @PathVariable("id") int id, @RequestBody SmsTemplate request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("템플릿 제목을 입력해주세요.");
        }
        if (request.getTemplate() == null || request.getTemplate().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("템플릿 내용을 입력해주세요.");
        }
        int updated = ss.updateTemplate(inst, id, request.getTitle(), request.getTemplate());
        return updated > 0 ? ResponseEntity.ok("상용구가 수정되었습니다.")
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body("상용구를 찾을 수 없습니다.");
    }

    @DeleteMapping(value = { "sms/template/{id}", "/sms/template/{id}" }, produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<String> deleteTemplate(HttpSession session, @PathVariable("id") int id) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 만료되었습니다.");
        }
        int deleted = ss.deleteTemplate(inst, id);
        return deleted > 0 ? ResponseEntity.ok("상용구가 삭제되었습니다.")
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body("상용구를 찾을 수 없습니다.");
    }

    /**
     * 폐기된 레거시 발송 엔드포인트. 410 Gone만 반환한다.
     *
     * <p>과금 우회 경로였다. 세션 기관(inst)을 확인하지 않고, refkey를 만들지 않으며,
     * {@code transmission_history_<inst>}에 이력을 전혀 남기지 않은 채 게이트웨이를 직접
     * 호출했다. 선불 충전 과금이 붙으면 이 경로로 나간 문자는 차감도 추적도 되지 않는다.
     *
     * <p>전 소스에서 호출자를 찾지 못해 차단만 하고 코드는 남겨둔다.
     * 아래 로그가 2주간 한 건도 남지 않으면 메서드째 제거한다.
     * 검색 키: {@code [sms/sendSMS][gone]}
     */
    @PostMapping(value = { "sms/sendSMS", "/sms/sendSMS" }, produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> sendSmsByLegacyContract(HttpServletRequest request) {
        log.warn("[sms/sendSMS][gone] 폐기된 발송 엔드포인트 호출됨. ip={}, xff={}, referer={}, userAgent={}",
                request.getRemoteAddr(),
                Optional.ofNullable(request.getHeader("X-Forwarded-For")).orElse("-"),
                Optional.ofNullable(request.getHeader("Referer")).orElse("-"),
                Optional.ofNullable(request.getHeader("User-Agent")).orElse("-"));
        return ResponseEntity.status(HttpStatus.GONE)
                .body("이 엔드포인트는 더 이상 사용되지 않습니다. /csm/api/external/sendSMS 를 사용하세요.");
    }

    @PostMapping(value = { "api/external/SMSRequest",
            "/api/external/SMSRequest" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public ResponseEntity<?> smsRequestCallback(
            @RequestBody(required = false) Map<String, Object> requestBody,
            @RequestParam(required = false) Map<String, String> requestParams) {
        Map<String, Object> payload = new HashMap<>();
        if (requestBody != null) {
            payload.putAll(requestBody);
        }
        if (requestParams != null) {
            requestParams.forEach((k, v) -> {
                if (!payload.containsKey(k)) {
                    payload.put(k, v);
                }
            });
        }
        Map<String, Object> normalized = normalizeCallbackPayload(payload);

        String refkey = readAsString(normalized, "refkey", "ref_key").trim();
        if (refkey.isBlank()) {
            log.warn("[api/external/SMSRequest] callback ignored: empty refkey, payloadKeys={}", payload.keySet());
            return ResponseEntity.ok().build();
        }
        Optional<SmsRefkey.Parsed> parsedRefkey = SmsRefkey.parse(refkey);
        boolean newFormat = parsedRefkey.isPresent();
        String inst;
        if (newFormat) {
            inst = parsedRefkey.get().instCode();
        } else {
            // 구형식({INST}{ts}{rand4}) 폴백. 배포 이전에 발송된 문자의 콜백이 뒤늦게 도착하는
            // 과도기용이다. 이 INFO 로그가 일정 기간 나오지 않으면 폴백 경로를 제거해도 된다.
            inst = refkey.length() >= 4 ? refkey.substring(0, 4) : "";
            log.info("[api/external/SMSRequest] legacy refkey fallback. refkey={}", refkey);
        }
        String resultCode = readAsString(normalized, "result", "resultcode", "result_code", "code", "status").trim();
        String status;
        if ("4100".equals(resultCode) || "6600".equals(resultCode)) {
            status = newFormat ? "DONE" : "전송완료";
        } else if (resultCode.isBlank()) {
            // 콜백 포맷 차이로 코드가 비어도 즉시 실패로 단정하지 않는다.
            // 신규 체계 행은 상태를 덮지 않고(SENT 유지), 구형식만 기존 동작을 유지한다.
            status = newFormat ? null : "전송중";
        } else {
            status = newFormat ? "ERROR" : "전송실패";
        }
        log.info("[api/external/SMSRequest] callback received inst={}, refkey={}, resultCode={}, status={}", inst,
                refkey, resultCode, status);

        try {
            if (status != null) {
                int updated = newFormat
                        ? ss.updateMessageHistoryStatusById(inst, parsedRefkey.get().historyId(), status)
                        : ss.updateMessageHistoryStatus(inst, refkey, status);
                if (updated == 0) {
                    log.warn("[api/external/SMSRequest] no history row updated. inst={}, refkey={}", inst, refkey);
                }
            }
        } catch (Exception e) {
            log.error("[api/external/SMSRequest] history update fail inst={}, refkey={}", inst, refkey, e);
        }

        try {
            String device = readAsString(normalized, "device");
            String cmsgId = readAsString(normalized, "cmsgid", "cmsg_id");
            String msgId = readAsString(normalized, "msgid", "msg_id");
            String phone = readAsString(normalized, "phone");
            String media = readAsString(normalized, "media");
            String toName = readAsString(normalized, "to_name", "toname");
            String unixTime = readAsString(normalized, "time", "unix_time", "unixtime");

            boolean hasAnyDetail = !(device.isBlank() && cmsgId.isBlank() && msgId.isBlank()
                    && phone.isBlank() && media.isBlank() && resultCode.isBlank());
            if (!hasAnyDetail) {
                log.warn("[api/external/SMSRequest] callback detail empty. skip insert. refkey={}", refkey);
            } else {
                ss.insertSendResult(inst, device, cmsgId, msgId, phone, media, toName, unixTime, resultCode, refkey);
            }
        } catch (Exception e) {
            log.error("[api/external/SMSRequest] save callback fail inst={}, refkey={}", inst, refkey, e);
        }
        return ResponseEntity.ok().build();
    }


    @GetMapping(value = { "rate", "/rate", "rate/", "/rate/", "message/rate", "/message/rate" }, produces = "text/html")
    public String ratePage(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        Userdata userinfo = ensureUserInfo(session, inst);
        model.addAttribute("info", userinfo);
        model.addAttribute("endVar", "on");
        model.addAttribute("st", "");
        model.addAttribute("kw", "");

        Map<String, Integer> usage = ss.getSendTypeUsage(inst);
        List<Instdata> iddata = ss.price(inst);
        List<Map<String, Object>> monthlyUsage = ss.getMonthlyUsage(inst);
        Instdata price = iddata.isEmpty() ? new Instdata() : iddata.get(0);

        // ── 금액은 전(錢) 단위 정수로 계산한다 ──
        //
        // 예전에는 double 로 곱했다. 9.6 은 double 로 정확히 표현되지 않아
        // (9.5999999999999996447...) 3건이면 28.799999999999997 이 된다.
        //
        // **템플릿이 소수점 0자리로 반올림하므로 지금은 화면 결과가 같다.**
        // 그건 보장이 아니라 우연이다 — 정확한 값이 반올림 경계(.5)에 걸리고
        // double 이 그 아래로 떨어지면 표시가 갈린다. 단가가 바뀌면 나타난다.
        // 볼륨 할인(8.7·29.9 등)이 배포되면 LMS·MMS 에서도 같은 오차가 난다.
        long smsUnitJeon = unitJeonOrZero(price.getSms_price());
        long lmsUnitJeon = unitJeonOrZero(price.getLms_price());
        long mmsUnitJeon = unitJeonOrZero(price.getMms_price());
        int smsCount = usage.getOrDefault("sms", 0);
        int lmsCount = usage.getOrDefault("lms", 0);
        int mmsCount = usage.getOrDefault("mms", 0);

        long smsTotalJeon = JeonFormat.multiply(smsUnitJeon, smsCount);
        long lmsTotalJeon = JeonFormat.multiply(lmsUnitJeon, lmsCount);
        long mmsTotalJeon = JeonFormat.multiply(mmsUnitJeon, mmsCount);
        long totalJeon = smsTotalJeon + lmsTotalJeon + mmsTotalJeon;

        BigDecimal smsPrice = JeonFormat.toWonDecimal(smsUnitJeon);
        BigDecimal lmsPrice = JeonFormat.toWonDecimal(lmsUnitJeon);
        BigDecimal mmsPrice = JeonFormat.toWonDecimal(mmsUnitJeon);
        BigDecimal smsTotal = JeonFormat.toWonDecimal(smsTotalJeon);
        BigDecimal lmsTotal = JeonFormat.toWonDecimal(lmsTotalJeon);
        BigDecimal mmsTotal = JeonFormat.toWonDecimal(mmsTotalJeon);
        BigDecimal total = JeonFormat.toWonDecimal(totalJeon);

        Map<String, Integer> thisMonthUsage = ss.getSendTypeUsageByMonth(inst, LocalDate.now());
        Map<String, Integer> lastMonthUsage = ss.getSendTypeUsageByMonth(inst, LocalDate.now().minusMonths(1));
        int totalThisMonth = thisMonthUsage.values().stream().mapToInt(Integer::intValue).sum();
        int totalLastMonth = lastMonthUsage.values().stream().mapToInt(Integer::intValue).sum();

        int smsThisMonth = thisMonthUsage.getOrDefault("sms", 0);
        int lmsThisMonth = thisMonthUsage.getOrDefault("lms", 0);
        int mmsThisMonth = thisMonthUsage.getOrDefault("mms", 0);
        long smsThisMonthJeon = JeonFormat.multiply(smsUnitJeon, smsThisMonth);
        long lmsThisMonthJeon = JeonFormat.multiply(lmsUnitJeon, lmsThisMonth);
        long mmsThisMonthJeon = JeonFormat.multiply(mmsUnitJeon, mmsThisMonth);
        long thisMonthTotalJeon = smsThisMonthJeon + lmsThisMonthJeon + mmsThisMonthJeon;

        BigDecimal smsTotalThisMonth = JeonFormat.toWonDecimal(smsThisMonthJeon);
        BigDecimal lmsTotalThisMonth = JeonFormat.toWonDecimal(lmsThisMonthJeon);
        BigDecimal mmsTotalThisMonth = JeonFormat.toWonDecimal(mmsThisMonthJeon);
        BigDecimal thisMonthTotal = JeonFormat.toWonDecimal(thisMonthTotalJeon);
        List<Map<String, Object>> monthlyBilling =
                buildMonthlyBillingRows(monthlyUsage, smsUnitJeon, lmsUnitJeon, mmsUnitJeon);

        model.addAttribute("thisMonthUsage", thisMonthUsage);
        model.addAttribute("lastMonthUsage", lastMonthUsage);
        model.addAttribute("totalThisMonth", totalThisMonth);
        model.addAttribute("totalLastMonth", totalLastMonth);
        model.addAttribute("smsThisMonth", smsThisMonth);
        model.addAttribute("lmsThisMonth", lmsThisMonth);
        model.addAttribute("mmsThisMonth", mmsThisMonth);
        model.addAttribute("smsTotalThisMonth", smsTotalThisMonth);
        model.addAttribute("lmsTotalThisMonth", lmsTotalThisMonth);
        model.addAttribute("mmsTotalThisMonth", mmsTotalThisMonth);
        model.addAttribute("thisMonthTotal", thisMonthTotal);
        model.addAttribute("monthlyUsage", monthlyUsage);
        model.addAttribute("monthlyBilling", monthlyBilling);
        model.addAttribute("smsPrice", smsPrice);
        model.addAttribute("lmsPrice", lmsPrice);
        model.addAttribute("mmsPrice", mmsPrice);
        model.addAttribute("smsCount", smsCount);
        model.addAttribute("lmsCount", lmsCount);
        model.addAttribute("mmsCount", mmsCount);
        model.addAttribute("smsTotal", smsTotal);
        model.addAttribute("lmsTotal", lmsTotal);
        model.addAttribute("mmsTotal", mmsTotal);
        model.addAttribute("total", total);
        model.addAttribute("list", usage);
        model.addAttribute("data", iddata);

        return "design/rate-management";
    }

    @GetMapping(value = { "monthlyUsage", "/monthlyUsage" })
    @ResponseBody
    public Object monthlyUsage(
            @RequestParam(value = "month", defaultValue = "all") String month,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Collections.emptyList();
        }
        if ("all".equals(month)) {
            List<Map<String, Object>> resultList = new ArrayList<>();
            List<Map<String, Object>> monthlyList = ss.getMonthlyUsage(inst);
            List<Instdata> prices = ss.price(inst);
            Instdata price = prices.isEmpty() ? new Instdata() : prices.get(0);
            // 전 단위 정수로 계산한다. double 은 소수 단가에서 오차가 난다.
            long smsUnitJeon = unitJeonOrZero(price.getSms_price());
            long lmsUnitJeon = unitJeonOrZero(price.getLms_price());
            long mmsUnitJeon = unitJeonOrZero(price.getMms_price());

            for (Map<String, Object> m : monthlyList) {
                String ym = String.valueOf(m.get("month"));
                int sms = ((Number) m.getOrDefault("sms", 0)).intValue();
                int lms = ((Number) m.getOrDefault("lms", 0)).intValue();
                int mms = ((Number) m.getOrDefault("mms", 0)).intValue();
                long totalJeon = JeonFormat.multiply(smsUnitJeon, sms)
                        + JeonFormat.multiply(lmsUnitJeon, lms)
                        + JeonFormat.multiply(mmsUnitJeon, mms);

                Map<String, Object> monthData = new HashMap<>();
                monthData.put("month", ym);
                monthData.put("sms", sms);
                monthData.put("lms", lms);
                monthData.put("mms", mms);
                monthData.put("smsPrice", JeonFormat.toWonDecimal(smsUnitJeon));
                monthData.put("lmsPrice", JeonFormat.toWonDecimal(lmsUnitJeon));
                monthData.put("mmsPrice", JeonFormat.toWonDecimal(mmsUnitJeon));
                monthData.put("total", JeonFormat.toWonDecimal(totalJeon));
                resultList.add(monthData);
            }
            return resultList;
        }

        List<Instdata> prices = ss.price(inst);
        Instdata price = prices.isEmpty() ? new Instdata() : prices.get(0);
        long smsUnitJeon = unitJeonOrZero(price.getSms_price());
        long lmsUnitJeon = unitJeonOrZero(price.getLms_price());
        long mmsUnitJeon = unitJeonOrZero(price.getMms_price());
        Map<String, Integer> usage = ss.getSendTypeUsageByMonth(inst, LocalDate.parse(month + "-01"));
        int sms = usage.getOrDefault("sms", 0);
        int lms = usage.getOrDefault("lms", 0);
        int mms = usage.getOrDefault("mms", 0);
        long totalJeon = JeonFormat.multiply(smsUnitJeon, sms)
                + JeonFormat.multiply(lmsUnitJeon, lms)
                + JeonFormat.multiply(mmsUnitJeon, mms);

        Map<String, Object> result = new HashMap<>();
        result.put("month", month);
        result.put("sms", sms);
        result.put("lms", lms);
        result.put("mms", mms);
        result.put("smsPrice", JeonFormat.toWonDecimal(smsUnitJeon));
        result.put("lmsPrice", JeonFormat.toWonDecimal(lmsUnitJeon));
        result.put("mmsPrice", JeonFormat.toWonDecimal(mmsUnitJeon));
        result.put("total", JeonFormat.toWonDecimal(totalJeon));
        return result;
    }

    @PostMapping({ "counsel", "/counsel" })
    public String postCounsel(HttpServletRequest request, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        try {
            CounselData counselData = buildCounselDataFromRequest(request, inst);
            Integer csIdx = transactionTemplate.execute(status -> {
                int idx = cs.insertCounselData(counselData);
                if (idx <= 0) {
                    status.setRollbackOnly();
                    return 0;
                }
                saveAdmissionPledgeFromRequest(inst, idx, request);

                for (CounselDataEntry entry : parseDynamicEntries(request, inst)) {
                    entry.setCs_idx((long) idx);
                    cs.insertCounselDataEntry(inst, entry);
                }
                for (Guardian guardian : Optional.ofNullable(counselData.getGuardians()).orElse(Collections.emptyList())) {
                    guardian.setCs_idx((long) idx);
                    if (isBlank(guardian.getName()) && isBlank(guardian.getRelationship())
                            && isBlank(guardian.getContact_number())) {
                        continue;
                    }
                    cs.insertGuardian(inst, guardian);
                }
                saveCounselLogSnapshot(inst, idx, request);
                if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
                    bindPendingCounselAudio(inst, idx, request);
                }
                if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
                    bindPendingCounselFiles(inst, idx, request);
                }
                long reservationId = parseLongSafely(request.getParameter("reservation_id"), 0L);
                if (reservationId > 0) {
                    cs.linkReservationToCounsel(inst, reservationId, idx, resolveReservationActor(inst, session));
                }
                return idx;
            });
            if (csIdx == null || csIdx <= 0) {
                return "";
            }
            return "redirect:/counsel/list";
        } catch (IllegalArgumentException e) {
            log.warn("[counsel] validation fail inst={}, err={}", inst, e.getMessage());
            return "redirect:/counsel/inpatient";
        } catch (Exception e) {
            log.error("[counsel] save fail inst={}", inst, e);
            return "";
        }
    }

    @PostMapping({ "counselupdate/{cs_idx}", "/counselupdate/{cs_idx}" })
    public String updateCounsel(
            @PathVariable("cs_idx") int csIdx,
            HttpServletRequest request,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }

        CounselData existing = cs.getCounselById(inst, csIdx);
        if (existing == null) {
            return "redirect:/counsel/list";
        }

        try {
            CounselData counselData = buildCounselDataFromRequest(request, inst);
            counselData.setCs_idx(csIdx);
            transactionTemplate.executeWithoutResult(status -> {
                cs.updateCounselData(counselData);
                saveAdmissionPledgeFromRequest(inst, csIdx, request);

                boolean hasDynamicFieldInput = request.getParameterMap().keySet().stream()
                        .anyMatch(k -> k != null && k.startsWith("field_"));
                if (hasDynamicFieldInput) {
                    cs.deleteCounselDataEntriesByCsIdx(inst, csIdx);
                    for (CounselDataEntry entry : parseDynamicEntries(request, inst)) {
                        entry.setCs_idx((long) csIdx);
                        cs.insertCounselDataEntry(inst, entry);
                    }
                }

                cs.deleteGuardiansByCsIdx(inst, csIdx);
                for (Guardian guardian : Optional.ofNullable(counselData.getGuardians()).orElse(Collections.emptyList())) {
                    guardian.setCs_idx((long) csIdx);
                    if (isBlank(guardian.getName()) && isBlank(guardian.getRelationship())
                            && isBlank(guardian.getContact_number())) {
                        continue;
                    }
                    cs.insertGuardian(inst, guardian);
                }
                saveCounselLogSnapshot(inst, csIdx, request);
                if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
                    bindPendingCounselAudio(inst, csIdx, request);
                }
                if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
                    bindPendingCounselFiles(inst, csIdx, request);
                }
                long reservationId = parseLongSafely(request.getParameter("reservation_id"), 0L);
                if (reservationId > 0) {
                    cs.linkReservationToCounsel(inst, reservationId, csIdx, resolveReservationActor(inst, session));
                }
            });
            return "redirect:/counsel/list";
        } catch (IllegalArgumentException e) {
            log.warn("[counselupdate] validation fail inst={}, cs_idx={}, err={}", inst, csIdx, e.getMessage());
            return "redirect:/counsel/inpatient?cs_idx=" + csIdx;
        } catch (Exception e) {
            log.error("[counselupdate] update fail inst={}, cs_idx={}", inst, csIdx, e);
            return "";
        }
    }

    @PostMapping({ "counsel/delete/{cs_idx}", "/counsel/delete/{cs_idx}" })
    @ResponseBody
    public Map<String, Object> counselDelete(@PathVariable("cs_idx") int csIdx, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return Map.of("result", "0", "message", "세션 만료");
        }
        int response = cs.counselDelete(inst, csIdx);
        if (response == 1) {
            return Map.of("result", "1");
        }
        return Map.of("result", "0", "message", "Delete failed");
    }

    @PostMapping(value = { "counsel/audio/upload",
            "/counsel/audio/upload" }, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseBody
    public ResponseEntity<?> uploadCounselAudio(
            @RequestParam("audio") MultipartFile audio,
            @RequestParam(value = "csIdx", required = false) Integer csIdx,
            @RequestParam(value = "tempKey", required = false) String tempKey,
            @RequestParam(value = "durationSeconds", required = false) Double durationSeconds,
            @RequestParam(value = "transcript", required = false) String transcript,
            HttpSession session,
            HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
            return featureDisabledResponse("녹음 기능이 비활성화되었습니다.");
        }
        if (audio == null || audio.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "업로드할 음성 파일이 없습니다."));
        }

        try {
            Path audioDir = resolveCounselAudioDir(inst);
            Files.createDirectories(audioDir);

            String originalFilename = Optional.ofNullable(audio.getOriginalFilename()).orElse("recording.webm");
            String normalizedMimeType = normalizeMimeType(audio.getContentType());
            String extension = resolveAudioFileExtension(originalFilename, normalizedMimeType);
            String storedFilename = buildStoredAudioFilename(extension);
            Path target = audioDir.resolve(storedFilename).normalize();

            if (!target.startsWith(audioDir)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("success", false, "message", "파일 경로가 유효하지 않습니다."));
            }

            try (InputStream in = audio.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }

            Integer normalizedCsIdx = (csIdx != null && csIdx > 0) ? csIdx : null;
            String normalizedTempKey = normalizedCsIdx == null ? sanitizeTempKey(tempKey) : "";
            if (normalizedCsIdx == null && normalizedTempKey.isBlank()) {
                normalizedTempKey = buildFallbackTempKey();
            }

            String frontendTranscript = safeString(transcript).trim();
            String clovaTranscript = transcribeWithClova(target, normalizedMimeType);
            String finalTranscript = clovaTranscript.isBlank() ? frontendTranscript : clovaTranscript;
            String transcriptSource = !clovaTranscript.isBlank() ? "clova"
                    : (!frontendTranscript.isBlank() ? "browser" : "");
            if (normalizedCsIdx != null && normalizedCsIdx > 0 && !finalTranscript.isBlank()) {
                cs.appendCounselContentIfMissing(inst, normalizedCsIdx, finalTranscript);
            }

            Userdata info = (Userdata) session.getAttribute("userInfo");
            String createdBy = info == null ? "" : safeString(info.getUs_col_02()).trim();
            long audioId = cs.insertCounselAudio(
                    inst,
                    normalizedCsIdx,
                    normalizedTempKey,
                    originalFilename,
                    storedFilename,
                    normalizedMimeType,
                    audio.getSize(),
                    durationSeconds,
                    finalTranscript,
                    createdBy);

            if (audioId <= 0) {
                return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "음성 저장 실패"));
            }

            Map<String, Object> row = cs.getCounselAudioById(inst, audioId);
            if (row == null) {
                return ResponseEntity.ok(Map.of("success", true, "audioId", audioId));
            }

            Map<String, Object> payload = toCounselAudioPayload(row, request);
            payload.put("transcriptSource", transcriptSource);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "item", payload));
        } catch (Exception e) {
            log.error("[counsel/audio/upload] fail inst={}, csIdx={}", inst, csIdx, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "녹음 파일 저장 중 오류"));
        }
    }

    @GetMapping({ "counsel/audio/list", "/counsel/audio/list" })
    @ResponseBody
    public ResponseEntity<?> listCounselAudio(
            @RequestParam(value = "csIdx", required = false) Integer csIdx,
            @RequestParam(value = "tempKey", required = false) String tempKey,
            HttpSession session,
            HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
            return featureDisabledResponse("녹음 기능이 비활성화되었습니다.");
        }

        try {
            String normalizedTempKey = sanitizeTempKey(tempKey);
            List<Map<String, Object>> rows = cs.getCounselAudioList(inst, csIdx, normalizedTempKey);
            enrichAudioTranscriptsIfNeeded(inst, rows);
            List<Map<String, Object>> payload = rows.stream()
                    .map(row -> toCounselAudioPayload(row, request))
                    .collect(Collectors.toList());
            return ResponseEntity.ok(Map.of("success", true, "list", payload));
        } catch (Exception e) {
            log.error("[counsel/audio/list] fail inst={}, csIdx={}", inst, csIdx, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "목록 조회 실패"));
        }
    }

    @GetMapping({ "counsel/audio/stream/{audioId}", "/counsel/audio/stream/{audioId}" })
    public ResponseEntity<?> streamCounselAudio(
            @PathVariable("audioId") long audioId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션 만료");
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("녹음 기능이 비활성화되었습니다.");
        }
        if (audioId <= 0) {
            return ResponseEntity.badRequest().body("invalid audio id");
        }

        try {
            Map<String, Object> row = cs.getCounselAudioById(inst, audioId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("audio not found");
            }

            String storedFilename = objectString(row.get("stored_filename")).trim();
            if (storedFilename.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("audio file not found");
            }

            Path baseDir = resolveCounselAudioDir(inst);
            Path file = baseDir.resolve(storedFilename).normalize();
            if (!file.startsWith(baseDir) || !Files.exists(file) || !Files.isRegularFile(file)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("audio file not found");
            }

            String mime = objectString(row.get("mime_type"));
            if (mime.isBlank()) {
                mime = Optional.ofNullable(Files.probeContentType(file)).orElse("application/octet-stream");
            }
            MediaType mediaType;
            try {
                mediaType = MediaType.parseMediaType(mime);
            } catch (Exception ignored) {
                mediaType = MediaType.APPLICATION_OCTET_STREAM;
            }

            InputStreamResource resource = new InputStreamResource(Files.newInputStream(file));
            String originalFilename = objectString(row.get("original_filename")).trim();
            if (originalFilename.isEmpty()) {
                originalFilename = storedFilename;
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + sanitizeHeaderFilename(originalFilename) + "\"")
                    .contentType(mediaType)
                    .contentLength(Files.size(file))
                    .body(resource);
        } catch (Exception e) {
            log.error("[counsel/audio/stream] fail inst={}, audioId={}", inst, audioId, e);
            return ResponseEntity.internalServerError().body("audio read fail");
        }
    }

    @PostMapping({ "counsel/audio/delete/{audioId}", "/counsel/audio/delete/{audioId}" })
    @ResponseBody
    public ResponseEntity<?> deleteCounselAudio(
            @PathVariable("audioId") long audioId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
            return featureDisabledResponse("녹음 기능이 비활성화되었습니다.");
        }
        if (audioId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "invalid audio id"));
        }

        try {
            Map<String, Object> row = cs.getCounselAudioById(inst, audioId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "not found"));
            }

            String storedFilename = objectString(row.get("stored_filename")).trim();
            Path baseDir = resolveCounselAudioDir(inst);
            Path file = storedFilename.isEmpty() ? null : baseDir.resolve(storedFilename).normalize();

            int dbDeleted = cs.deleteCounselAudioById(inst, audioId);
            boolean fileDeleted = false;
            if (file != null && file.startsWith(baseDir) && Files.exists(file)) {
                fileDeleted = Files.deleteIfExists(file);
            }

            return ResponseEntity.ok(Map.of("success", dbDeleted > 0, "fileDeleted", fileDeleted));
        } catch (Exception e) {
            log.error("[counsel/audio/delete] fail inst={}, audioId={}", inst, audioId, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "삭제 중 오류"));
        }
    }

    @PostMapping({ "counsel/audio/retranscribe/{audioId}", "/counsel/audio/retranscribe/{audioId}" })
    @ResponseBody
    public ResponseEntity<?> retranscribeCounselAudio(
            @PathVariable("audioId") long audioId,
            HttpSession session,
            HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
            return featureDisabledResponse("녹음 기능이 비활성화되었습니다.");
        }
        if (audioId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "invalid audio id"));
        }

        try {
            Map<String, Object> row = cs.getCounselAudioById(inst, audioId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "not found"));
            }

            String storedFilename = objectString(row.get("stored_filename")).trim();
            if (storedFilename.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "audio file not found"));
            }

            Path baseDir = resolveCounselAudioDir(inst);
            Path file = baseDir.resolve(storedFilename).normalize();
            if (!file.startsWith(baseDir) || !Files.exists(file) || !Files.isRegularFile(file)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "audio file not found"));
            }

            String mimeType = objectString(row.get("mime_type"));
            String normalizedMimeType = normalizeMimeType(mimeType);
            String transcript = transcribeWithClova(file, normalizedMimeType);
            if (transcript.isBlank()) {
                if (normalizedMimeType.contains("webm")) {
                    return ResponseEntity.badRequest().body(Map.of(
                            "success", false,
                            "code", "unsupported_format",
                            "message", "webm 포맷은 텍스트 재변환을 지원하지 않습니다. mp4/ogg/wav로 다시 녹음해 주세요."));
                }
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                        "success", false,
                        "code", "stt_failed",
                        "message", "텍스트 변환에 실패했습니다. 잠시 후 다시 시도해 주세요."));
            }

            cs.updateCounselAudioTranscript(inst, audioId, transcript);
            int rowCsIdx = (int) parseLongObject(row.get("cs_idx"), 0L);
            if (rowCsIdx > 0) {
                cs.appendCounselContentIfMissing(inst, rowCsIdx, transcript);
            }

            Map<String, Object> updated = cs.getCounselAudioById(inst, audioId);
            if (updated == null) {
                return ResponseEntity.ok(Map.of("success", true, "audioId", audioId));
            }

            Map<String, Object> payload = toCounselAudioPayload(updated, request);
            payload.put("transcriptSource", "clova");
            return ResponseEntity.ok(Map.of("success", true, "item", payload));
        } catch (Exception e) {
            log.error("[counsel/audio/retranscribe] fail inst={}, audioId={}", inst, audioId, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "재변환 중 오류"));
        }
    }

    @PostMapping(value = { "counsel/file/upload",
            "/counsel/file/upload" }, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseBody
    public ResponseEntity<?> uploadCounselFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "csIdx", required = false) Integer csIdx,
            @RequestParam(value = "tempKey", required = false) String tempKey,
            HttpSession session,
            HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
            return featureDisabledResponse("파일 업로드 기능이 비활성화되었습니다.");
        }
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "업로드할 파일이 없습니다."));
        }

        try {
            Path fileDir = resolveCounselFileDir(inst);
            Files.createDirectories(fileDir);

            String originalFilename = Optional.ofNullable(file.getOriginalFilename()).orElse("counsel-file");
            String extension = resolveGenericFileExtension(originalFilename);
            String storedFilename = buildStoredCounselFileFilename(extension);
            Path target = fileDir.resolve(storedFilename).normalize();
            if (!target.startsWith(fileDir)) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "파일 경로가 유효하지 않습니다."));
            }

            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }

            Integer normalizedCsIdx = (csIdx != null && csIdx > 0) ? csIdx : null;
            String normalizedTempKey = normalizedCsIdx == null ? sanitizeTempKey(tempKey) : "";
            if (normalizedCsIdx == null && normalizedTempKey.isBlank()) {
                normalizedTempKey = buildFallbackTempKey();
            }

            Userdata info = (Userdata) session.getAttribute("userInfo");
            String createdBy = info == null ? "" : safeString(info.getUs_col_02()).trim();
            String mimeType = normalizeMimeType(file.getContentType());
            if (mimeType.isBlank()) {
                mimeType = Optional.ofNullable(Files.probeContentType(target)).orElse("application/octet-stream");
            }
            long fileId = cs.insertCounselFile(
                    inst,
                    normalizedCsIdx,
                    normalizedTempKey,
                    originalFilename,
                    storedFilename,
                    mimeType,
                    file.getSize(),
                    createdBy);
            if (fileId <= 0) {
                return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "파일 저장 실패"));
            }

            Map<String, Object> row = cs.getCounselFileById(inst, fileId);
            if (row == null) {
                return ResponseEntity.ok(Map.of("success", true, "fileId", fileId));
            }
            Map<String, Object> payload = toCounselFilePayload(row, request);
            return ResponseEntity.ok(Map.of("success", true, "item", payload));
        } catch (Exception e) {
            log.error("[counsel/file/upload] fail inst={}, csIdx={}", inst, csIdx, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "파일 저장 중 오류"));
        }
    }

    @GetMapping({ "counsel/file/list", "/counsel/file/list" })
    @ResponseBody
    public ResponseEntity<?> listCounselFile(
            @RequestParam(value = "csIdx", required = false) Integer csIdx,
            @RequestParam(value = "tempKey", required = false) String tempKey,
            HttpSession session,
            HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
            return featureDisabledResponse("파일 업로드 기능이 비활성화되었습니다.");
        }
        try {
            String normalizedTempKey = sanitizeTempKey(tempKey);
            List<Map<String, Object>> rows = cs.getCounselFileList(inst, csIdx, normalizedTempKey);
            List<Map<String, Object>> payload = rows.stream()
                    .map(row -> toCounselFilePayload(row, request))
                    .collect(Collectors.toList());
            return ResponseEntity.ok(Map.of("success", true, "list", payload));
        } catch (Exception e) {
            log.error("[counsel/file/list] fail inst={}, csIdx={}", inst, csIdx, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "목록 조회 실패"));
        }
    }

    @GetMapping({ "counsel/file/download/{fileId}", "/counsel/file/download/{fileId}" })
    public ResponseEntity<?> downloadCounselFile(
            @PathVariable("fileId") long fileId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션 만료");
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("파일 업로드 기능이 비활성화되었습니다.");
        }
        if (fileId <= 0) {
            return ResponseEntity.badRequest().body("invalid file id");
        }

        try {
            Map<String, Object> row = cs.getCounselFileById(inst, fileId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("file not found");
            }

            String storedFilename = objectString(row.get("stored_filename")).trim();
            if (storedFilename.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("file not found");
            }

            Path baseDir = resolveCounselFileDir(inst);
            Path file = baseDir.resolve(storedFilename).normalize();
            if (!file.startsWith(baseDir) || !Files.exists(file) || !Files.isRegularFile(file)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("file not found");
            }

            String mime = objectString(row.get("mime_type")).trim();
            if (mime.isBlank()) {
                mime = Optional.ofNullable(Files.probeContentType(file)).orElse("application/octet-stream");
            }
            MediaType mediaType;
            try {
                mediaType = MediaType.parseMediaType(mime);
            } catch (Exception ignored) {
                mediaType = MediaType.APPLICATION_OCTET_STREAM;
            }

            String originalFilename = objectString(row.get("original_filename")).trim();
            if (originalFilename.isEmpty()) {
                originalFilename = storedFilename;
            }

            InputStreamResource resource = new InputStreamResource(Files.newInputStream(file));
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + sanitizeHeaderFilename(originalFilename) + "\"")
                    .contentType(mediaType)
                    .contentLength(Files.size(file))
                    .body(resource);
        } catch (Exception e) {
            log.error("[counsel/file/download] fail inst={}, fileId={}", inst, fileId, e);
            return ResponseEntity.internalServerError().body("file download fail");
        }
    }

    @PostMapping({ "counsel/file/delete/{fileId}", "/counsel/file/delete/{fileId}" })
    @ResponseBody
    public ResponseEntity<?> deleteCounselFile(
            @PathVariable("fileId") long fileId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
            return featureDisabledResponse("파일 업로드 기능이 비활성화되었습니다.");
        }
        if (fileId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "invalid file id"));
        }

        try {
            Map<String, Object> row = cs.getCounselFileById(inst, fileId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "not found"));
            }

            String storedFilename = objectString(row.get("stored_filename")).trim();
            Path baseDir = resolveCounselFileDir(inst);
            Path file = storedFilename.isEmpty() ? null : baseDir.resolve(storedFilename).normalize();

            int dbDeleted = cs.deleteCounselFileById(inst, fileId);
            boolean fileDeleted = false;
            if (file != null && file.startsWith(baseDir) && Files.exists(file)) {
                fileDeleted = Files.deleteIfExists(file);
            }

            return ResponseEntity.ok(Map.of("success", dbDeleted > 0, "fileDeleted", fileDeleted));
        } catch (Exception e) {
            log.error("[counsel/file/delete] fail inst={}, fileId={}", inst, fileId, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "삭제 중 오류"));
        }
    }

    @PostMapping({ "counsel/file/extract/{fileId}", "/counsel/file/extract/{fileId}" })
    @ResponseBody
    public ResponseEntity<?> extractCounselFileText(
            @PathVariable("fileId") long fileId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
            return featureDisabledResponse("파일 업로드 기능이 비활성화되었습니다.");
        }
        if (fileId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "invalid file id"));
        }

        try {
            Map<String, Object> row = cs.getCounselFileById(inst, fileId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "not found"));
            }

            String storedFilename = objectString(row.get("stored_filename")).trim();
            if (storedFilename.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "file not found"));
            }

            Path baseDir = resolveCounselFileDir(inst);
            Path file = baseDir.resolve(storedFilename).normalize();
            if (!file.startsWith(baseDir) || !Files.exists(file) || !Files.isRegularFile(file)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "file not found"));
            }

            String originalFilename = objectString(row.get("original_filename"));
            String mimeType = objectString(row.get("mime_type"));
            String extractedText = extractTextFromCounselFile(file, originalFilename, mimeType);
            if (extractedText.isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                        "success", false,
                        "message", "문서에서 텍스트를 추출하지 못했습니다."));
            }
            cs.updateCounselFileExtractedText(inst, fileId, extractedText);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "text", extractedText));
        } catch (Exception e) {
            log.error("[counsel/file/extract] fail inst={}, fileId={}", inst, fileId, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "텍스트 추출 중 오류"));
        }
    }

    @PostMapping({ "counsel/summary/generate", "/counsel/summary/generate" })
    @ResponseBody
    public ResponseEntity<?> generateCounselSummary(
            @RequestBody Map<String, Object> requestBody,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }

        String rawContent = objectString(requestBody == null ? null : requestBody.get("content")).trim();
        if (rawContent.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "요약할 상담 내용이 없습니다."));
        }
        if (openAiApiKey == null || openAiApiKey.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                    "success", false,
                    "message", "OpenAI API 키가 설정되지 않았습니다."));
        }

        OpenAiSummaryResult summaryResult = summarizeCounselWithOpenAi(rawContent);
        if (!summaryResult.success()) {
            return ResponseEntity.status(summaryResult.status()).body(Map.of(
                    "success", false,
                    "message", summaryResult.message()));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "summary", summaryResult.summary(),
                "provider", "openai"));
    }

    @PostMapping({ "counsel/audio/summary/{audioId}", "/counsel/audio/summary/{audioId}" })
    @ResponseBody
    public ResponseEntity<?> generateCounselAudioSummary(
            @PathVariable("audioId") long audioId,
            HttpSession session,
            HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
            return featureDisabledResponse("녹음 기능이 비활성화되었습니다.");
        }
        if (audioId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "invalid audio id"));
        }

        try {
            Map<String, Object> row = cs.getCounselAudioById(inst, audioId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "not found"));
            }

            String currentSummary = objectString(row.get("summary_text")).trim();
            if (!currentSummary.isBlank()) {
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "summary", currentSummary,
                        "item", toCounselAudioPayload(row, request),
                        "cached", true));
            }

            String transcript = objectString(row.get("transcript")).trim();
            if (transcript.isBlank()) {
                String storedFilename = objectString(row.get("stored_filename")).trim();
                String normalizedMimeType = normalizeMimeType(objectString(row.get("mime_type")));
                if (!storedFilename.isBlank()) {
                    Path baseDir = resolveCounselAudioDir(inst);
                    Path file = baseDir.resolve(storedFilename).normalize();
                    if (file.startsWith(baseDir) && Files.exists(file) && Files.isRegularFile(file)) {
                        String regenerated = transcribeWithClova(file, normalizedMimeType);
                        if (!regenerated.isBlank()) {
                            transcript = regenerated;
                            cs.updateCounselAudioTranscript(inst, audioId, regenerated);
                            int rowCsIdx = (int) parseLongObject(row.get("cs_idx"), 0L);
                            if (rowCsIdx > 0) {
                                cs.appendCounselContentIfMissing(inst, rowCsIdx, regenerated);
                            }
                            Map<String, Object> refreshed = cs.getCounselAudioById(inst, audioId);
                            if (refreshed != null) {
                                row = refreshed;
                            }
                        } else if (normalizedMimeType.contains("webm")) {
                            return ResponseEntity.badRequest().body(Map.of(
                                    "success", false,
                                    "code", "unsupported_format",
                                    "message", "webm 포맷은 요약 전 텍스트 변환을 지원하지 않습니다. mp4/ogg/wav로 다시 업로드해 주세요."));
                        }
                    }
                }
            }
            if (transcript.isBlank()) {
                String msg = isClovaSpeechConfigured()
                        ? "요약할 녹취 원문이 없습니다. 텍스트 재시도를 먼저 실행해 주세요."
                        : "음성 전사 설정이 없어 요약할 녹취 원문을 만들 수 없습니다.";
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", msg));
            }
            if (openAiApiKey == null || openAiApiKey.isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                        "success", false,
                        "message", "OpenAI API 키가 설정되지 않았습니다."));
            }

            String filename = objectString(row.get("original_filename")).trim();
            OpenAiSummaryResult summaryResult = summarizeAttachmentWithOpenAi("녹취", transcript, filename);
            if (!summaryResult.success()) {
                return ResponseEntity.status(summaryResult.status()).body(Map.of(
                        "success", false,
                        "message", summaryResult.message()));
            }

            cs.updateCounselAudioSummary(inst, audioId, summaryResult.summary());
            Map<String, Object> updated = cs.getCounselAudioById(inst, audioId);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "summary", summaryResult.summary(),
                    "item", toCounselAudioPayload(updated, request),
                    "cached", false));
        } catch (Exception e) {
            log.error("[counsel/audio/summary] fail inst={}, audioId={}", inst, audioId, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "요약 생성 중 오류"));
        }
    }

    @PostMapping({ "counsel/file/summary/{fileId}", "/counsel/file/summary/{fileId}" })
    @ResponseBody
    public ResponseEntity<?> generateCounselFileSummary(
            @PathVariable("fileId") long fileId,
            HttpSession session,
            HttpServletRequest request) {
        String inst = ensureInst(session);
        if (inst == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "세션 만료"));
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
            return featureDisabledResponse("파일 업로드 기능이 비활성화되었습니다.");
        }
        if (fileId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "invalid file id"));
        }

        try {
            Map<String, Object> row = cs.getCounselFileById(inst, fileId);
            if (row == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "not found"));
            }

            String currentSummary = objectString(row.get("summary_text")).trim();
            if (!currentSummary.isBlank()) {
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "summary", currentSummary,
                        "item", toCounselFilePayload(row, request),
                        "cached", true));
            }

            String extractedText = objectString(row.get("extracted_text")).trim();
            if (extractedText.isBlank()) {
                String storedFilename = objectString(row.get("stored_filename")).trim();
                Path baseDir = resolveCounselFileDir(inst);
                Path file = storedFilename.isEmpty() ? null : baseDir.resolve(storedFilename).normalize();
                if (file == null || !file.startsWith(baseDir) || !Files.exists(file) || !Files.isRegularFile(file)) {
                    return ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(Map.of("success", false, "message", "file not found"));
                }
                extractedText = extractTextFromCounselFile(
                        file,
                        objectString(row.get("original_filename")),
                        objectString(row.get("mime_type")));
                if (extractedText.isBlank()) {
                    return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                            .body(Map.of("success", false, "message", "문서에서 텍스트를 추출하지 못했습니다."));
                }
                cs.updateCounselFileExtractedText(inst, fileId, extractedText);
                row = cs.getCounselFileById(inst, fileId);
            }

            if (openAiApiKey == null || openAiApiKey.isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                        "success", false,
                        "message", "OpenAI API 키가 설정되지 않았습니다."));
            }

            String filename = objectString(row.get("original_filename")).trim();
            OpenAiSummaryResult summaryResult = summarizeAttachmentWithOpenAi("첨부문서", extractedText, filename);
            if (!summaryResult.success()) {
                return ResponseEntity.status(summaryResult.status()).body(Map.of(
                        "success", false,
                        "message", summaryResult.message()));
            }

            cs.updateCounselFileSummary(inst, fileId, summaryResult.summary());
            Map<String, Object> updated = cs.getCounselFileById(inst, fileId);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "summary", summaryResult.summary(),
                    "item", toCounselFilePayload(updated, request),
                    "cached", false));
        } catch (Exception e) {
            log.error("[counsel/file/summary] fail inst={}, fileId={}", inst, fileId, e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", "요약 생성 중 오류"));
        }
    }

    @PostMapping("counsel/ListSetting")
    @ResponseBody
    public ResponseEntity<?> saveOrder(HttpSession session, @RequestBody List<OrderedItem> orderedItems) {
        String inst = (String) session.getAttribute("inst");
        if (inst == null || inst.isBlank()) {
            return ResponseEntity.status(401).body("세션 만료");
        }

        try {
            Set<String> hiddenListColumns = getHiddenListColumns();
            List<OrderedItem> filteredItems = Optional.ofNullable(orderedItems)
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(Objects::nonNull)
                    .filter(item -> item.getColumn() != null && !item.getColumn().isBlank())
                    .filter(item -> !isHiddenListColumn(item.getColumn(), hiddenListColumns))
                    .toList();

            log.info("[ListSetting] inst={} received={} filteredItems={}", inst,
                    orderedItems == null ? 0 : orderedItems.size(), filteredItems.size());

            counselListService.replaceAllLoop(inst, filteredItems);

            log.info("[ListSetting] saved OK inst={}", inst);
            return ResponseEntity.ok("OK:" + filteredItems.size());
        } catch (Exception e) {
            log.error("[ListSetting] save error inst={}", inst, e);
            return ResponseEntity.status(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("ERR: " + e.getMessage());
        }
    }

    private void bindPendingCounselAudio(String inst, int csIdx, HttpServletRequest request) {
        if (csIdx <= 0 || request == null) {
            return;
        }
        String tempKey = sanitizeTempKey(request.getParameter("audio_temp_key"));
        if (tempKey.isBlank()) {
            return;
        }
        try {
            cs.bindCounselAudioByTempKey(inst, tempKey, csIdx);
            syncCounselContentFromAudioTranscripts(inst, csIdx);
        } catch (Exception e) {
            log.warn("[counsel/audio/bind] fail inst={}, csIdx={}, err={}", inst, csIdx, e.toString());
        }
    }

    private void bindPendingCounselFiles(String inst, int csIdx, HttpServletRequest request) {
        if (csIdx <= 0 || request == null) {
            return;
        }
        String tempKey = sanitizeTempKey(request.getParameter("file_temp_key"));
        if (tempKey.isBlank()) {
            return;
        }
        try {
            cs.bindCounselFileByTempKey(inst, tempKey, csIdx);
        } catch (Exception e) {
            log.warn("[counsel/file/bind] fail inst={}, csIdx={}, err={}", inst, csIdx, e.toString());
        }
    }

    private void syncCounselContentFromAudioTranscripts(String inst, int csIdx) {
        if (csIdx <= 0) {
            return;
        }
        try {
            List<Map<String, Object>> rows = cs.getCounselAudioList(inst, csIdx, null);
            enrichAudioTranscriptsIfNeeded(inst, rows);
            if (rows == null || rows.isEmpty()) {
                return;
            }
            for (Map<String, Object> row : rows) {
                String transcript = objectString(row.get("transcript")).trim();
                if (transcript.isEmpty()) {
                    continue;
                }
                cs.appendCounselContentIfMissing(inst, csIdx, transcript);
            }
        } catch (Exception e) {
            log.warn("[counsel/audio/sync] fail inst={}, csIdx={}, err={}", inst, csIdx, e.toString());
        }
    }

    private void enrichAudioTranscriptsIfNeeded(String inst, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }

        Path baseDir = resolveCounselAudioDir(inst);
        for (Map<String, Object> row : rows) {
            if (row == null) {
                continue;
            }
            String transcript = objectString(row.get("transcript")).trim();
            if (!transcript.isEmpty()) {
                continue;
            }

            long audioId = parseLongObject(row.get("id"), 0L);
            if (audioId <= 0) {
                continue;
            }

            String storedFilename = objectString(row.get("stored_filename")).trim();
            if (storedFilename.isEmpty()) {
                continue;
            }

            try {
                Path file = baseDir.resolve(storedFilename).normalize();
                if (!file.startsWith(baseDir) || !Files.exists(file) || !Files.isRegularFile(file)) {
                    continue;
                }

                String mimeType = objectString(row.get("mime_type"));
                String generated = transcribeWithClova(file, mimeType);
                if (generated.isBlank()) {
                    continue;
                }

                row.put("transcript", generated);
                cs.updateCounselAudioTranscript(inst, audioId, generated);

                int rowCsIdx = (int) parseLongObject(row.get("cs_idx"), 0L);
                if (rowCsIdx > 0) {
                    cs.appendCounselContentIfMissing(inst, rowCsIdx, generated);
                }
            } catch (Exception e) {
                log.warn("[counsel/audio/transcript-backfill] fail inst={}, audioId={}, err={}",
                        inst, audioId, e.toString());
            }
        }
    }

    private Path resolveCounselAudioDir(String inst) {
        return Paths.get(counselAudioBaseDir, sanitizeInstDirName(inst)).toAbsolutePath().normalize();
    }

    private Path resolveCounselFileDir(String inst) {
        return Paths.get(counselFileBaseDir, sanitizeInstDirName(inst)).toAbsolutePath().normalize();
    }

    private String sanitizeInstDirName(String inst) {
        if (inst == null) {
            return "unknown";
        }
        String normalized = inst.trim();
        return normalized.replaceAll("[^A-Za-z0-9_\\-]", "_");
    }

    private String normalizeMimeType(String mimeType) {
        String normalized = safeString(mimeType).trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return "";
        }
        int sep = normalized.indexOf(';');
        if (sep >= 0) {
            normalized = normalized.substring(0, sep).trim();
        }
        return normalized;
    }

    private String resolveAudioFileExtension(String filename, String contentType) {
        String extension = "";
        if (filename != null) {
            int idx = filename.lastIndexOf('.');
            if (idx > -1 && idx < filename.length() - 1) {
                extension = filename.substring(idx + 1).toLowerCase(Locale.ROOT);
            }
        }
        if (!extension.isBlank()) {
            return extension;
        }
        String mime = normalizeMimeType(contentType);
        if (mime.contains("webm")) {
            return "webm";
        }
        if (mime.contains("mpeg") || mime.contains("mp3")) {
            return "mp3";
        }
        if (mime.contains("m4a") || mime.contains("mp4")) {
            return "m4a";
        }
        if (mime.contains("aac")) {
            return "aac";
        }
        if (mime.contains("ac3")) {
            return "ac3";
        }
        if (mime.contains("flac")) {
            return "flac";
        }
        if (mime.contains("ogg")) {
            return "ogg";
        }
        if (mime.contains("wav")) {
            return "wav";
        }
        return "webm";
    }

    private String resolveGenericFileExtension(String filename) {
        if (filename == null) {
            return "bin";
        }
        String name = filename.trim();
        int idx = name.lastIndexOf('.');
        if (idx < 0 || idx >= name.length() - 1) {
            return "bin";
        }
        String ext = name.substring(idx + 1).replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
        return ext.isBlank() ? "bin" : ext;
    }

    private String buildStoredAudioFilename(String extension) {
        String ext = (extension == null || extension.isBlank()) ? "webm"
                : extension.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
        if (ext.isBlank()) {
            ext = "webm";
        }
        String stamp = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date());
        String rand = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return stamp + "_" + rand + "." + ext;
    }

    private String buildStoredCounselFileFilename(String extension) {
        String ext = (extension == null || extension.isBlank()) ? "bin"
                : extension.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
        if (ext.isBlank()) {
            ext = "bin";
        }
        String stamp = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date());
        String rand = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return "file_" + stamp + "_" + rand + "." + ext;
    }

    private String buildFallbackTempKey() {
        String stamp = new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date());
        String rand = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        return "tmp_" + stamp + "_" + rand;
    }

    private String sanitizeTempKey(String tempKey) {
        if (tempKey == null) {
            return "";
        }
        return tempKey.trim().replaceAll("[^A-Za-z0-9_\\-]", "");
    }

    private String sanitizeHeaderFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "recording";
        }
        return filename.replace("\"", "").replace("\r", "").replace("\n", "");
    }

    private String buildCounselAudioStreamUrl(HttpServletRequest request, long audioId) {
        String ctx = request == null ? "" : safeString(request.getContextPath());
        if (ctx.endsWith("/")) {
            ctx = ctx.substring(0, ctx.length() - 1);
        }
        return ctx + "/counsel/audio/stream/" + audioId;
    }

    private String buildCounselFileDownloadUrl(HttpServletRequest request, long fileId) {
        String ctx = request == null ? "" : safeString(request.getContextPath());
        if (ctx.endsWith("/")) {
            ctx = ctx.substring(0, ctx.length() - 1);
        }
        return ctx + "/counsel/file/download/" + fileId;
    }

    private Map<String, Object> toCounselAudioPayload(Map<String, Object> row, HttpServletRequest request) {
        if (row == null) {
            return Collections.emptyMap();
        }

        long id = parseLongObject(row.get("id"), 0L);
        Map<String, Object> out = new HashMap<>();
        out.put("id", id);
        out.put("csIdx", parseLongObject(row.get("cs_idx"), 0L));
        out.put("tempKey", objectString(row.get("temp_key")));
        out.put("originalFilename", objectString(row.get("original_filename")));
        out.put("storedFilename", objectString(row.get("stored_filename")));
        out.put("mimeType", objectString(row.get("mime_type")));
        out.put("fileSize", parseLongObject(row.get("file_size"), 0L));
        out.put("durationSeconds", row.get("duration_seconds"));
        out.put("transcript", objectString(row.get("transcript")));
        out.put("summaryText", objectString(row.get("summary_text")));
        out.put("createdBy", objectString(row.get("created_by")));
        out.put("createdAt", row.get("created_at"));
        out.put("updatedAt", row.get("updated_at"));
        out.put("streamUrl", buildCounselAudioStreamUrl(request, id));
        return out;
    }

    private Map<String, Object> toCounselFilePayload(Map<String, Object> row, HttpServletRequest request) {
        if (row == null) {
            return Collections.emptyMap();
        }

        long id = parseLongObject(row.get("id"), 0L);
        Map<String, Object> out = new HashMap<>();
        out.put("id", id);
        out.put("csIdx", parseLongObject(row.get("cs_idx"), 0L));
        out.put("tempKey", objectString(row.get("temp_key")));
        out.put("originalFilename", objectString(row.get("original_filename")));
        out.put("storedFilename", objectString(row.get("stored_filename")));
        out.put("mimeType", objectString(row.get("mime_type")));
        out.put("fileSize", parseLongObject(row.get("file_size"), 0L));
        out.put("extractedText", objectString(row.get("extracted_text")));
        out.put("summaryText", objectString(row.get("summary_text")));
        out.put("createdBy", objectString(row.get("created_by")));
        out.put("createdAt", row.get("created_at"));
        out.put("updatedAt", row.get("updated_at"));
        out.put("downloadUrl", buildCounselFileDownloadUrl(request, id));
        return out;
    }

    private String extractTextFromCounselFile(Path filePath, String originalFilename, String mimeType) {
        if (filePath == null || !Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            return "";
        }
        try {
            String ext = resolveGenericFileExtension(originalFilename);
            if (ext.isBlank() || "bin".equals(ext)) {
                ext = resolveGenericFileExtension(filePath.getFileName().toString());
            }

            String extracted;
            if ("pdf".equals(ext)) {
                extracted = extractTextFromPdfFile(filePath);
            } else if ("docx".equals(ext)) {
                extracted = extractTextFromDocxFile(filePath);
            } else if (isImageExtension(ext)) {
                extracted = extractTextFromImageWithOpenAi(filePath, mimeType);
            } else if (isTextLikeExtension(ext)) {
                extracted = extractTextFromUtf8TextFile(filePath);
            } else {
                extracted = "";
            }
            return normalizeExtractedText(extracted, 12000);
        } catch (Exception e) {
            log.warn("[counsel/file/extract] parse fail file={}, err={}", filePath, e.toString());
            return "";
        }
    }

    private boolean isImageExtension(String ext) {
        return Set.of("jpg", "jpeg", "png", "gif", "bmp", "webp", "tif", "tiff")
                .contains(safeString(ext).toLowerCase(Locale.ROOT));
    }

    private boolean isTextLikeExtension(String ext) {
        return Set.of("txt", "csv", "md", "json", "xml", "html", "htm", "log", "rtf")
                .contains(safeString(ext).toLowerCase(Locale.ROOT));
    }

    private String extractTextFromUtf8TextFile(Path filePath) {
        try {
            return Files.readString(filePath, StandardCharsets.UTF_8);
        } catch (Exception e) {
            try {
                byte[] bytes = Files.readAllBytes(filePath);
                return new String(bytes, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
                return "";
            }
        }
    }

    private String extractTextFromDocxFile(Path filePath) {
        try (InputStream in = Files.newInputStream(filePath);
                XWPFDocument document = new XWPFDocument(in);
                XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        } catch (Exception e) {
            log.warn("[counsel/file/extract-docx] fail file={}, err={}", filePath, e.toString());
            return "";
        }
    }

    private String extractTextFromPdfFile(Path filePath) {
        try (PDDocument document = loadPdfDocumentCompat(filePath)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            log.warn("[counsel/file/extract-pdf] fail file={}, err={}", filePath, e.toString());
            return "";
        }
    }

    private PDDocument loadPdfDocumentCompat(Path filePath) throws Exception {
        if (filePath == null) {
            throw new IllegalArgumentException("filePath is null");
        }

        // PDFBox 3.x: org.apache.pdfbox.Loader.loadPDF(File)
        try {
            Class<?> loaderClass = Class.forName("org.apache.pdfbox.Loader");
            Method loadPdfMethod = loaderClass.getMethod("loadPDF", java.io.File.class);
            Object loaded = loadPdfMethod.invoke(null, filePath.toFile());
            if (loaded instanceof PDDocument document) {
                return document;
            }
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            // PDFBox 2.x 환경으로 fallback
        }

        // PDFBox 2.x: PDDocument.load(File)
        Method legacyLoad = PDDocument.class.getMethod("load", java.io.File.class);
        Object loaded = legacyLoad.invoke(null, filePath.toFile());
        if (loaded instanceof PDDocument document) {
            return document;
        }
        throw new IllegalStateException("Unsupported PDFBox runtime");
    }

    private String extractTextFromImageWithOpenAi(Path imageFile, String mimeType) {
        String endpoint = resolveOpenAiResponsesEndpoint();
        String apiKey = safeString(openAiApiKey).trim();
        if (endpoint.isBlank() || apiKey.isBlank() || imageFile == null) {
            return "";
        }

        try {
            byte[] imageBytes = Files.readAllBytes(imageFile);
            if (imageBytes.length == 0) {
                return "";
            }

            String mediaType = normalizeMimeType(mimeType);
            if (mediaType.isBlank()) {
                mediaType = normalizeMimeType(Files.probeContentType(imageFile));
            }
            if (mediaType.isBlank()) {
                mediaType = "image/png";
            }
            String imageDataUrl = "data:" + mediaType + ";base64," + Base64.getEncoder().encodeToString(imageBytes);

            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", safeString(openAiModel).isBlank() ? "gpt-4.1-mini" : safeString(openAiModel).trim());
            body.put("max_output_tokens", 1200);

            ArrayNode input = body.putArray("input");
            ObjectNode message = input.addObject();
            message.put("role", "user");
            ArrayNode content = message.putArray("content");

            ObjectNode promptNode = content.addObject();
            promptNode.put("type", "input_text");
            promptNode.put("text", """
                    이미지 문서에서 보이는 텍스트를 한국어 기준으로 최대한 정확히 추출해라.
                    임의 요약/추측 금지, 원문에 있는 정보만 출력.
                    표/줄바꿈은 가능한 유지하고 일반 텍스트로만 출력해라.
                    """);

            ObjectNode imageNode = content.addObject();
            imageNode.put("type", "input_image");
            imageNode.put("image_url", imageDataUrl);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(45))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("[openai] image extract fail status={} body={}", response.statusCode(),
                        truncateLogBody(response.body()));
                return "";
            }
            return extractSummaryFromOpenAiResponse(response.body());
        } catch (Exception e) {
            log.warn("[openai] image extract error {}", e.toString());
            return "";
        }
    }

    private String normalizeExtractedText(String text, int maxLength) {
        String normalized = safeString(text)
                .replace("\r", "\n")
                .replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
        if (normalized.isBlank()) {
            return "";
        }
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, maxLength);
    }

    private static String objectString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static long parseLongObject(Object value, long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number num) {
            return num.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String transcribeWithClova(Path audioFile, String mimeType) {
        String endpoint = resolveClovaInvokeEndpoint();
        if (endpoint.isBlank() || clovaSecretKey == null || clovaSecretKey.isBlank() || audioFile == null) {
            return "";
        }
        if (!Files.exists(audioFile) || !Files.isRegularFile(audioFile)) {
            return "";
        }

        try {
            byte[] mediaBytes = Files.readAllBytes(audioFile);
            String boundary = "----CsmClovaBoundary" + java.util.UUID.randomUUID().toString().replace("-", "");
            String fileName = audioFile.getFileName().toString();
            String mediaType = normalizeMimeType(mimeType);
            if (mediaType.isBlank()) {
                mediaType = normalizeMimeType(Files.probeContentType(audioFile));
            }
            if (mediaType.isBlank()) {
                mediaType = "application/octet-stream";
            }
            if (mediaType.contains("webm")) {
                log.warn("[clova] skip webm audio. file={} mime={}", fileName, mediaType);
                return "";
            }

            String paramsJson = "{\"language\":\"ko-KR\",\"completion\":\"sync\",\"fullText\":true}";

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            writeMultipartTextPart(bos, boundary, "params", paramsJson, "application/json; charset=UTF-8");
            writeMultipartFilePart(bos, boundary, "media", fileName, mediaType, mediaBytes);
            bos.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Accept", "application/json")
                    .header("X-CLOVASPEECH-API-KEY", clovaSecretKey.trim())
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bos.toByteArray()))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("[clova] stt fail status={} body={}", response.statusCode(), truncateLogBody(response.body()));
                return "";
            }
            return extractTranscriptFromClovaResponse(response.body());
        } catch (Exception e) {
            log.warn("[clova] stt call error {}", e.toString());
            return "";
        }
    }

    private String resolveClovaInvokeEndpoint() {
        String base = clovaInvokeUrl == null ? "" : clovaInvokeUrl.trim();
        if (base.isBlank()) {
            return "";
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.contains("/recognizer/")) {
            return base;
        }
        return base + "/recognizer/upload";
    }

    private void writeMultipartTextPart(
            ByteArrayOutputStream bos,
            String boundary,
            String name,
            String value,
            String contentType) throws IOException {
        bos.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        bos.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        if (contentType != null && !contentType.isBlank()) {
            bos.write(("Content-Type: " + contentType + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        bos.write("\r\n".getBytes(StandardCharsets.UTF_8));
        bos.write((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
        bos.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private void writeMultipartFilePart(
            ByteArrayOutputStream bos,
            String boundary,
            String name,
            String filename,
            String contentType,
            byte[] data) throws IOException {
        bos.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        bos.write(
                ("Content-Disposition: form-data; name=\"" + name + "\"; filename=\"" + sanitizeHeaderFilename(filename)
                        + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        bos.write(("Content-Type: "
                + (contentType == null || contentType.isBlank() ? "application/octet-stream" : contentType)
                + "\r\n").getBytes(StandardCharsets.UTF_8));
        bos.write("\r\n".getBytes(StandardCharsets.UTF_8));
        bos.write(data == null ? new byte[0] : data);
        bos.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private String extractTranscriptFromClovaResponse(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            List<String> candidates = new ArrayList<>();

            collectTranscriptCandidate(candidates, root.path("text").asText(""));
            collectTranscriptCandidate(candidates, root.path("fullText").asText(""));

            JsonNode segments = root.path("segments");
            if (segments.isArray()) {
                StringBuilder sb = new StringBuilder();
                for (JsonNode segment : segments) {
                    String segmentText = segment.path("text").asText("").trim();
                    if (!segmentText.isEmpty()) {
                        if (sb.length() > 0) {
                            sb.append(' ');
                        }
                        sb.append(segmentText);
                    }
                }
                collectTranscriptCandidate(candidates, sb.toString());
            }

            JsonNode result = root.path("result");
            if (!result.isMissingNode()) {
                collectTranscriptCandidate(candidates, result.path("text").asText(""));
                collectTranscriptCandidate(candidates, result.path("fullText").asText(""));
            }

            if (candidates.isEmpty()) {
                return "";
            }
            return candidates.stream()
                    .max((a, b) -> Integer.compare(a.length(), b.length()))
                    .orElse("");
        } catch (Exception e) {
            log.warn("[clova] parse fail {}", e.toString());
            return "";
        }
    }

    private void collectTranscriptCandidate(List<String> out, String text) {
        String normalized = normalizeTranscriptText(text);
        if (!normalized.isBlank()) {
            out.add(normalized);
        }
    }

    private String normalizeTranscriptText(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }

    private String truncateLogBody(String body) {
        String v = body == null ? "" : body.replaceAll("\\s+", " ").trim();
        int max = 500;
        if (v.length() <= max) {
            return v;
        }
        return v.substring(0, max) + "...";
    }

    private record OpenAiSummaryResult(boolean success, String summary, HttpStatus status, String message) {
        static OpenAiSummaryResult success(String summary) {
            return new OpenAiSummaryResult(true, summary, HttpStatus.OK, "");
        }

        static OpenAiSummaryResult failure(HttpStatus status, String message) {
            return new OpenAiSummaryResult(false, "", status, message);
        }
    }

    private OpenAiSummaryResult summarizeCounselWithOpenAi(String content) {
        String clipped = clipSummarySourceText(content, 12000);
        if (clipped.isBlank()) {
            return OpenAiSummaryResult.failure(HttpStatus.BAD_REQUEST, "요약할 상담 내용이 없습니다.");
        }
        return summarizeWithOpenAi(buildCounselSummaryPrompt(clipped), 500);
    }

    private OpenAiSummaryResult summarizeAttachmentWithOpenAi(String sourceType, String content, String filename) {
        String clipped = clipSummarySourceText(content, 12000);
        if (clipped.isBlank()) {
            return OpenAiSummaryResult.failure(HttpStatus.BAD_REQUEST, "요약할 원문이 없습니다.");
        }
        return summarizeWithOpenAi(buildAttachmentSummaryPrompt(sourceType, clipped, filename), 500);
    }

    private OpenAiSummaryResult summarizeWithOpenAi(String prompt, int maxOutputTokens) {
        String endpoint = resolveOpenAiResponsesEndpoint();
        String apiKey = safeString(openAiApiKey).trim();
        if (endpoint.isBlank() || apiKey.isBlank()) {
            return OpenAiSummaryResult.failure(HttpStatus.BAD_REQUEST, "OpenAI API 키가 설정되지 않았습니다.");
        }
        String normalizedPrompt = safeString(prompt).trim();
        if (normalizedPrompt.isBlank()) {
            return OpenAiSummaryResult.failure(HttpStatus.BAD_REQUEST, "요약할 내용이 없습니다.");
        }

        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", safeString(openAiModel).isBlank() ? "gpt-4.1-mini" : safeString(openAiModel).trim());
            body.put("max_output_tokens", maxOutputTokens);

            ArrayNode input = body.putArray("input");
            ObjectNode message = input.addObject();
            message.put("role", "user");
            ArrayNode messageContents = message.putArray("content");
            ObjectNode text = messageContents.addObject();
            text.put("type", "input_text");
            text.put("text", normalizedPrompt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(40))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("[openai] summary fail status={} body={}", response.statusCode(),
                        truncateLogBody(response.body()));
                return resolveOpenAiFailureResult(response.statusCode(), response.body());
            }
            String summary = extractSummaryFromOpenAiResponse(response.body());
            if (summary.isBlank()) {
                return OpenAiSummaryResult.failure(HttpStatus.BAD_GATEWAY, "요약 결과를 생성하지 못했습니다.");
            }
            return OpenAiSummaryResult.success(summary);
        } catch (Exception e) {
            log.warn("[openai] summary call error {}", e.toString());
            return OpenAiSummaryResult.failure(HttpStatus.BAD_GATEWAY, "OpenAI 호출 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }

    private OpenAiSummaryResult resolveOpenAiFailureResult(int statusCode, String responseBody) {
        HttpStatus status = HttpStatus.resolve(statusCode);
        if (status == null) {
            status = HttpStatus.BAD_GATEWAY;
        }

        String code = "";
        String type = "";
        String upstreamMessage = "";
        try {
            JsonNode root = objectMapper.readTree(safeString(responseBody));
            JsonNode error = root.path("error");
            code = safeString(error.path("code").asText("")).trim();
            type = safeString(error.path("type").asText("")).trim();
            upstreamMessage = safeString(error.path("message").asText("")).trim();
        } catch (Exception ignored) {
            // 응답 본문 파싱 실패 시 기본 메시지 사용
        }

        if (statusCode == 429 && "insufficient_quota".equalsIgnoreCase(code)) {
            return OpenAiSummaryResult.failure(HttpStatus.TOO_MANY_REQUESTS,
                    "OpenAI 사용 한도(쿼터)를 초과했습니다. OpenAI 결제/사용량을 확인해 주세요.");
        }
        if (statusCode == 429) {
            return OpenAiSummaryResult.failure(HttpStatus.TOO_MANY_REQUESTS,
                    "요청이 많아 OpenAI 호출이 제한되었습니다. 잠시 후 다시 시도해 주세요.");
        }
        if (statusCode == 401 || "invalid_api_key".equalsIgnoreCase(code)) {
            return OpenAiSummaryResult.failure(HttpStatus.UNAUTHORIZED,
                    "OpenAI API 키가 유효하지 않습니다. 설정값을 확인해 주세요.");
        }
        if (statusCode >= 500 && statusCode < 600) {
            return OpenAiSummaryResult.failure(HttpStatus.BAD_GATEWAY,
                    "OpenAI 서버 응답이 불안정합니다. 잠시 후 다시 시도해 주세요.");
        }
        if (!upstreamMessage.isBlank()) {
            return OpenAiSummaryResult.failure(status, "OpenAI 오류: " + upstreamMessage);
        }
        if (!type.isBlank()) {
            return OpenAiSummaryResult.failure(status, "OpenAI 오류(" + type + ")가 발생했습니다.");
        }
        return OpenAiSummaryResult.failure(status, "요약 생성에 실패했습니다. 잠시 후 다시 시도해 주세요.");
    }

    private String resolveOpenAiResponsesEndpoint() {
        String base = safeString(openAiBaseUrl).trim();
        if (base.isBlank()) {
            return "";
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/responses")) {
            return base;
        }
        if (base.endsWith("/v1")) {
            return base + "/responses";
        }
        return base + "/v1/responses";
    }

    private String clipSummarySourceText(String content, int maxChars) {
        String normalized = safeString(content).replace("\r", "\n").trim();
        if (normalized.isBlank()) {
            return "";
        }
        if (normalized.length() <= maxChars) {
            return normalized;
        }
        return normalized.substring(0, maxChars);
    }

    private String buildCounselSummaryPrompt(String content) {
        return """
                너는 입원상담 기록 정리 도우미다.
                아래 상담 내용을 한국어로 간결하게 요약해라.

                출력 형식(각 항목 한 줄):
                핵심상태: ...
                추정병명: ...
                입원의사: ...
                특이사항: ...
                다음조치: ...

                규칙:
                - 근거 없는 추측은 금지.
                - 원문에 없는 정보는 쓰지 말 것.
                - 정보가 없으면 "미확인"으로 작성.
                - 5줄 이외의 설명은 출력하지 말 것.

                상담 내용:
                """ + content;
    }

    private String buildAttachmentSummaryPrompt(String sourceType, String content, String filename) {
        String kind = safeString(sourceType).isBlank() ? "첨부자료" : safeString(sourceType).trim();
        String safeFilename = safeString(filename).trim();
        return """
                너는 입원상담 보조자료 요약 도우미다.
                아래 %s 원문을 한국어로 간결하게 요약해라.

                출력 형식(각 항목 한 줄):
                핵심내용: ...
                환자상태: ...
                위험요소: ...
                입원판단포인트: ...
                추가확인사항: ...

                규칙:
                - 근거 없는 추측은 금지.
                - 원문에 없는 정보는 쓰지 말 것.
                - 정보가 없으면 "미확인"으로 작성.
                - 5줄 이외의 설명은 출력하지 말 것.
                - 파일명이 있으면 문맥 파악에만 참고하고, 파일명만으로 추정하지 말 것.

                파일명:
                %s

                원문:
                %s
                """.formatted(kind, safeFilename.isBlank() ? "미확인" : safeFilename, content);
    }

    private String extractSummaryFromOpenAiResponse(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            List<String> candidates = new ArrayList<>();

            JsonNode outputText = root.path("output_text");
            if (outputText.isTextual()) {
                collectSummaryCandidate(candidates, outputText.asText(""));
            } else if (outputText.isArray()) {
                for (JsonNode textNode : outputText) {
                    collectSummaryCandidate(candidates, textNode.asText(""));
                }
            }

            JsonNode output = root.path("output");
            if (output.isArray()) {
                for (JsonNode item : output) {
                    JsonNode contents = item.path("content");
                    if (!contents.isArray()) {
                        continue;
                    }
                    for (JsonNode c : contents) {
                        collectSummaryCandidate(candidates, c.path("text").asText(""));
                        collectSummaryCandidate(candidates, c.path("output_text").asText(""));
                    }
                }
            }

            if (candidates.isEmpty()) {
                return "";
            }
            return candidates.stream()
                    .max((a, b) -> Integer.compare(a.length(), b.length()))
                    .orElse("");
        } catch (Exception e) {
            log.warn("[openai] summary parse fail {}", e.toString());
            return "";
        }
    }

    private void collectSummaryCandidate(List<String> out, String text) {
        String normalized = normalizeSummaryText(text);
        if (!normalized.isBlank()) {
            out.add(normalized);
        }
    }

    private String normalizeSummaryText(String text) {
        String value = safeString(text).replace("\r", "\n").trim();
        if (value.isBlank()) {
            return "";
        }
        if (value.startsWith("```")) {
            value = value.replaceAll("(?s)^```[a-zA-Z]*\\n", "").replaceAll("(?s)\\n```$", "").trim();
        }
        value = value.replaceAll("\\n{3,}", "\n\n");
        return value;
    }

    private CounselData buildCounselDataFromRequest(HttpServletRequest request, String inst) throws Exception {
        return buildCounselDataFromRequest(request, inst, false);
    }

    private CounselData buildCounselDataFromRequest(HttpServletRequest request, String inst, boolean allowBlankPatientName) throws Exception {
        CounselData counselData = new CounselData();
        counselData.setInst(inst);

        String csCol01Plain = safeString(request.getParameter("cs_col_01")).trim();
        if (csCol01Plain.isEmpty()) {
            if (!allowBlankPatientName) {
                throw new IllegalArgumentException("환자명은 필수입니다.");
            }
            counselData.setCs_col_01("");
            counselData.setCs_col_01_hash(null);
        } else {
            counselData.setCs_col_01(aes.encryptHexECB(csCol01Plain));
            counselData.setCs_col_01_hash(hashSHA256(csCol01Plain));
        }

        counselData.setCs_col_02(request.getParameter("cs_col_02"));
        counselData.setCs_col_03(request.getParameter("cs_col_03"));
        counselData.setCs_col_04(request.getParameter("cs_col_04"));
        counselData.setCs_col_05(request.getParameter("cs_col_05"));
        counselData.setCs_col_06(request.getParameter("cs_col_06"));
        counselData.setCs_col_07(
                joinWithOptionalText(request.getParameter("cs_col_07"), request.getParameter("cs_col_07_text")));
        counselData.setCs_col_08(
                joinWithOptionalText(request.getParameter("cs_col_08"), request.getParameter("cs_col_08_text")));
        counselData.setCs_col_09(request.getParameter("cs_col_09"));
        counselData.setCs_col_10(request.getParameter("cs_col_10"));
        counselData.setCs_col_11(request.getParameter("cs_col_11"));
        counselData.setCs_col_12(request.getParameter("cs_col_12"));

        counselData.setCs_col_16(request.getParameter("cs_col_16"));
        counselData.setCs_col_17(request.getParameter("cs_col_17"));
        counselData.setCs_col_18(request.getParameter("cs_col_18"));
        counselData.setCs_col_19(request.getParameter("cs_col_19"));
        counselData.setCs_col_20(request.getParameter("cs_col_20"));
        counselData.setCs_col_21(request.getParameter("cs_col_21"));
        counselData.setCs_col_22(request.getParameter("cs_col_22"));
        counselData.setCs_col_23(request.getParameter("cs_col_23"));
        counselData.setCs_col_24(request.getParameter("cs_col_24"));
        counselData.setCs_col_25(request.getParameter("cs_col_25"));
        counselData.setCs_col_26(request.getParameter("cs_col_26"));
        counselData.setCs_col_27(request.getParameter("cs_col_27"));
        counselData.setCs_col_28(request.getParameter("cs_col_28"));
        counselData.setCs_col_29(request.getParameter("cs_col_29"));
        counselData.setCs_col_30(request.getParameter("cs_col_30"));
        counselData.setCs_col_31(request.getParameter("cs_col_31"));
        counselData.setCs_col_32(request.getParameter("cs_col_32"));
        counselData.setCs_col_33(request.getParameter("cs_col_33"));
        counselData.setCs_col_34(request.getParameter("cs_col_34"));
        counselData.setCs_col_35(request.getParameter("cs_col_35"));
        counselData.setCs_col_36(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        counselData.setCs_col_37(request.getParameter("cs_col_37"));
        counselData.setCs_col_38(request.getParameter("cs_col_38"));
        counselData.setCs_col_39(request.getParameter("cs_col_39"));
        counselData.setCs_col_40(request.getParameter("cs_col_40"));
        counselData.setCs_col_41(request.getParameter("cs_col_41"));
        counselData.setCs_col_42(request.getParameter("cs_col_42"));

        List<Guardian> guardians = new ArrayList<>();
        String[] guardianNames = Optional.ofNullable(request.getParameterValues("cs_col_13[]"))
                .orElse(request.getParameterValues("cs_col_13"));
        String[] relationships = Optional.ofNullable(request.getParameterValues("cs_col_14[]"))
                .orElse(request.getParameterValues("cs_col_14"));
        String[] contactNumbers = Optional.ofNullable(request.getParameterValues("cs_col_15[]"))
                .orElse(request.getParameterValues("cs_col_15"));

        int maxLength = Math.max(
                guardianNames == null ? 0 : guardianNames.length,
                Math.max(relationships == null ? 0 : relationships.length,
                        contactNumbers == null ? 0 : contactNumbers.length));
        for (int i = 0; i < maxLength; i++) {
            String name = guardianNames != null && i < guardianNames.length ? guardianNames[i] : "";
            String relation = relationships != null && i < relationships.length ? relationships[i] : "";
            String phone = contactNumbers != null && i < contactNumbers.length ? contactNumbers[i] : "";
            if (isBlank(name) && isBlank(relation) && isBlank(phone)) {
                continue;
            }

            Guardian guardian = new Guardian();
            if (!isBlank(name) && !isLikelyHex(name)) {
                guardian.setName(aes.encryptHexECB(name));
                guardian.setName_hash(hashSHA256(name));
            }
            guardian.setRelationship(relation);
            if (!isBlank(phone) && !isLikelyHex(phone)) {
                guardian.setContact_number(aes.encryptHexECB(phone));
                guardian.setContact_number_hash(hashSHA256(phone));
            }
            guardians.add(guardian);
        }
        counselData.setGuardians(guardians);
        return counselData;
    }

    private void saveAdmissionPledgeFromRequest(String inst, int csIdx, HttpServletRequest request) {
        if (csIdx <= 0) {
            return;
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_ADMISSION_PLEDGE)) {
            return;
        }

        boolean required = "Y".equalsIgnoreCase(safeString(request.getParameter("admission_pledge_required")));
        if (!required) {
            cs.deleteAdmissionPledge(inst, csIdx);
            return;
        }

        String agreedYn = "Y".equalsIgnoreCase(safeString(request.getParameter("admission_agreed_yn"))) ? "Y" : "N";
        String signerName = safeString(request.getParameter("admission_signer_name")).trim();
        if (signerName.isEmpty()) {
            signerName = safeString(request.getParameter("cs_col_01")).trim();
        }
        String signerRelation = safeString(request.getParameter("admission_signer_relation")).trim();
        String guardianName = safeString(request.getParameter("admission_guardian_name")).trim();
        String guardianRelation = safeString(request.getParameter("admission_guardian_relation")).trim();
        String guardianAddr = safeString(request.getParameter("admission_guardian_addr")).trim();
        String guardianPhone = safeString(request.getParameter("admission_guardian_phone")).trim();
        String guardianCostYn = "Y".equalsIgnoreCase(safeString(request.getParameter("admission_guardian_cost_yn"))) ? "Y"
                : "N";
        String subGuardianName = safeString(request.getParameter("admission_sub_guardian_name")).trim();
        String subGuardianRelation = safeString(request.getParameter("admission_sub_guardian_relation")).trim();
        String subGuardianAddr = safeString(request.getParameter("admission_sub_guardian_addr")).trim();
        String subGuardianPhone = safeString(request.getParameter("admission_sub_guardian_phone")).trim();
        String subGuardianCostYn = "Y".equalsIgnoreCase(safeString(request.getParameter("admission_sub_guardian_cost_yn"))) ? "Y"
                : "N";
        String signedAt = safeString(request.getParameter("admission_signed_at")).trim();
        if (signedAt.isEmpty()) {
            signedAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        }
        String pledgeText = safeString(request.getParameter("admission_pledge_text")).trim();
        if (pledgeText.isEmpty()) {
            pledgeText = DEFAULT_ADMISSION_PLEDGE_TEXT;
        }
        String signatureData = normalizeSignatureData(request.getParameter("admission_signature_data"));
        String pageInkData = normalizePageInkData(request.getParameter("admission_page_ink_data"));

        if (!"Y".equals(agreedYn)) {
            log.warn("[admission-pledge] invalid input. clear row. inst={}, cs_idx={}", inst, csIdx);
            cs.deleteAdmissionPledge(inst, csIdx);
            return;
        }

        Map<String, Object> pledge = new HashMap<>();
        pledge.put("agreed_yn", agreedYn);
        pledge.put("signer_name", signerName);
        pledge.put("signer_relation", signerRelation);
        pledge.put("guardian_name", guardianName);
        pledge.put("guardian_relation", guardianRelation);
        pledge.put("guardian_addr", guardianAddr);
        pledge.put("guardian_phone", guardianPhone);
        pledge.put("guardian_cost_yn", guardianCostYn);
        pledge.put("sub_guardian_name", subGuardianName);
        pledge.put("sub_guardian_relation", subGuardianRelation);
        pledge.put("sub_guardian_addr", subGuardianAddr);
        pledge.put("sub_guardian_phone", subGuardianPhone);
        pledge.put("sub_guardian_cost_yn", subGuardianCostYn);
        pledge.put("signed_at", signedAt);
        pledge.put("pledge_text", pledgeText);
        pledge.put("signature_data", signatureData);
        pledge.put("page_ink_data", pageInkData);
        cs.upsertAdmissionPledge(inst, csIdx, pledge);
    }

    private String normalizeSignatureData(String rawSignature) {
        String signature = safeString(rawSignature).trim();
        if (signature.isBlank()) {
            return "";
        }
        if (isValidPngDataUrl(signature, 1_500_000)) {
            return signature;
        }
        if (signature.length() > 4_000_000) {
            return "";
        }
        try {
            JsonNode node = objectMapper.readTree(signature);
            if (node == null || !node.isObject()) {
                return "";
            }
            String primary = firstValidSignatureImage(node, "primary", "main", "signer", "final_signature", "signature");
            if (primary.isBlank()) {
                return "";
            }
            String guardian = firstValidSignatureImage(node, "guardian", "guardian_signature", "primary_guardian");
            String subGuardian = firstValidSignatureImage(node, "sub_guardian", "subGuardian", "sub_guardian_signature",
                    "secondary_guardian");

            ObjectNode out = objectMapper.createObjectNode();
            out.put("version", 2);
            out.put("primary", primary);
            if (!guardian.isBlank()) {
                out.put("guardian", guardian);
            }
            if (!subGuardian.isBlank()) {
                out.put("sub_guardian", subGuardian);
            }

            String normalized = objectMapper.writeValueAsString(out);
            return normalized.length() <= 4_000_000 ? normalized : "";
        } catch (Exception e) {
            return "";
        }
    }

    private String normalizePageInkData(String rawPageInk) {
        String pageInk = safeString(rawPageInk).trim();
        if (pageInk.isBlank()) {
            return "";
        }
        if (!isValidPngDataUrl(pageInk, 3_000_000)) {
            return "";
        }
        return pageInk;
    }

    private String firstValidSignatureImage(JsonNode node, String... keys) {
        if (node == null || keys == null) {
            return "";
        }
        for (String key : keys) {
            if (isBlank(key) || !node.has(key)) {
                continue;
            }
            String value = safeString(node.path(key).asText()).trim();
            if (isValidPngDataUrl(value, 1_500_000)) {
                return value;
            }
        }
        return "";
    }

    private boolean isValidPngDataUrl(String value, int maxLen) {
        String text = safeString(value).trim();
        if (text.isBlank()) {
            return false;
        }
        if (!text.startsWith("data:image/png;base64,")) {
            return false;
        }
        if (text.length() > maxLen) {
            return false;
        }
        return true;
    }

    private void saveCounselLogSnapshot(String inst, int csIdx, HttpServletRequest request) {
        try {
            String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String counselAt = safeString(request.getParameter("cs_col_16")).trim();
            if (counselAt.isEmpty()) {
                counselAt = now.substring(0, 10);
            }

            CounselLog logRow = new CounselLog();
            logRow.setCs_idx(csIdx);
            String patientName = safeString(request.getParameter("cs_col_01")).trim();
            logRow.setName(encryptCounselLogName(patientName));
            logRow.setCounsel_content(safeString(request.getParameter("cs_col_32")));
            logRow.setCounsel_method(safeString(request.getParameter("cs_col_18")));
            logRow.setCounsel_result(safeString(request.getParameter("cs_col_19")));
            logRow.setCounsel_name(safeString(request.getParameter("cs_col_17")));
            logRow.setCounsel_at(counselAt);

            int logIdx = cs.insertCounselLog(inst, logRow);
            if (logIdx <= 0) {
                return;
            }

            for (CounselLogGuardian guardian : parseCounselLogGuardiansFromRequest(request, counselAt)) {
                guardian.setLog_idx(logIdx);
                cs.insertCounselLogGuardian(inst, guardian);
            }
        } catch (Exception e) {
            log.warn("[counsel] log snapshot save fail inst={}, cs_idx={}, err={}", inst, csIdx, e.toString());
        }
    }

    private String encryptCounselLogName(String plainName) {
        String normalized = safeString(plainName).trim();
        if (normalized.isEmpty()) {
            return "";
        }
        try {
            return aes.encryptHexECB(normalized);
        } catch (Exception e) {
            log.warn("[counsel-log] patient name encrypt fail; save raw. err={}", e.toString());
            return normalized;
        }
    }

    private List<CounselLog> normalizeCounselLogs(List<CounselLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return Collections.emptyList();
        }
        for (CounselLog row : logs) {
            normalizeCounselLog(row);
        }
        return logs;
    }

    private void normalizeCounselLog(CounselLog row) {
        if (row == null) {
            return;
        }
        String rawName = safeString(row.getName()).trim();
        if (!isLikelyHex(rawName)) {
            return;
        }
        try {
            String decrypted = mysqlAesDecryptHexToUtf8(rawName, aesKey);
            if (decrypted != null) {
                row.setName(decrypted);
            }
        } catch (Exception e) {
            log.debug("[counsel-log] patient name decrypt skip idx={}, err={}", row.getIdx(), e.toString());
        }
    }

    private List<CounselLogGuardian> parseCounselLogGuardiansFromRequest(HttpServletRequest request, String counselAt) {
        List<CounselLogGuardian> guardians = new ArrayList<>();
        String[] guardianNames = Optional.ofNullable(request.getParameterValues("cs_col_13[]"))
                .orElse(request.getParameterValues("cs_col_13"));
        String[] relationships = Optional.ofNullable(request.getParameterValues("cs_col_14[]"))
                .orElse(request.getParameterValues("cs_col_14"));
        String[] contactNumbers = Optional.ofNullable(request.getParameterValues("cs_col_15[]"))
                .orElse(request.getParameterValues("cs_col_15"));

        int maxLength = Math.max(
                guardianNames == null ? 0 : guardianNames.length,
                Math.max(relationships == null ? 0 : relationships.length,
                        contactNumbers == null ? 0 : contactNumbers.length));
        for (int i = 0; i < maxLength; i++) {
            String name = guardianNames != null && i < guardianNames.length ? safeString(guardianNames[i]).trim() : "";
            String relation = relationships != null && i < relationships.length ? safeString(relationships[i]).trim()
                    : "";
            String phone = contactNumbers != null && i < contactNumbers.length ? safeString(contactNumbers[i]).trim()
                    : "";
            if (name.isEmpty() && relation.isEmpty() && phone.isEmpty()) {
                continue;
            }

            CounselLogGuardian guardian = new CounselLogGuardian();
            guardian.setCounsel_guardian(name);
            guardian.setCounsel_relationship(relation);
            guardian.setCounsel_number(phone);
            guardian.setCounsel_at(counselAt);
            guardians.add(guardian);
        }
        return guardians;
    }

    private List<CounselDataEntry> parseDynamicEntries(HttpServletRequest request, String inst) {
        Map<String, Object> categoryDataMap = cs.getCategoryData(inst);
        @SuppressWarnings("unchecked")
        Map<String, String> fieldTypeMapping = (Map<String, String>) categoryDataMap.getOrDefault(
                "fieldTypeMapping", Collections.emptyMap());

        List<CounselDataEntry> entries = new ArrayList<>();
        Map<String, String[]> parameterMap = request.getParameterMap();
        for (Map.Entry<String, String[]> parameter : parameterMap.entrySet()) {
            String parameterName = parameter.getKey();
            if (!parameterName.startsWith("field_")) {
                continue;
            }
            String baseParam = normalizeFieldBase(parameterName);
            String[] parts = baseParam.split("_");
            if (parts.length < 3) {
                continue;
            }
            Long categoryId;
            Long subcategoryId;
            try {
                categoryId = Long.parseLong(parts[1]);
                subcategoryId = Long.parseLong(parts[2]);
            } catch (NumberFormatException e) {
                continue;
            }

            String[] values = parameter.getValue();
            if (values == null || values.length == 0) {
                continue;
            }

            List<String> processedValues = new ArrayList<>();
            for (String value : values) {
                if (value == null || value.isBlank()) {
                    continue;
                }
                processedValues.add(value.trim());
            }
            if (processedValues.isEmpty()) {
                continue;
            }

            CounselDataEntry entry = new CounselDataEntry();
            entry.setCategory_id(categoryId);
            entry.setSubcategory_id(subcategoryId);
            entry.setValue(String.join("|", processedValues));
            entry.setFieldType(fieldTypeMapping.get(baseParam));
            entries.add(entry);
        }
        return entries;
    }

    private String normalizeFieldBase(String parameterName) {
        String base = parameterName;
        if (base.endsWith("_details")) {
            base = base.substring(0, base.length() - "_details".length());
        }
        if (base.endsWith("_select")) {
            base = base.substring(0, base.length() - "_select".length());
        }
        if (base.endsWith("_checkbox")) {
            base = base.substring(0, base.length() - "_checkbox".length());
        }
        if (base.endsWith("_radio")) {
            base = base.substring(0, base.length() - "_radio".length());
        }
        if (base.endsWith("_text")) {
            base = base.substring(0, base.length() - "_text".length());
        }
        return base;
    }

    private String joinWithOptionalText(String value, String text) {
        if (isBlank(text)) {
            return value;
        }
        if (isBlank(value)) {
            return text.trim();
        }
        return value + "," + text.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** 공통 모델 세팅(유저/템플릿/카드/발신번호/카테고리 등) */
    private void populateCommon(Model model, String inst, Userdata userinfo) {
        // 1) 유저 리스트
        Userdata ud = new Userdata();
        ud.setUs_col_04(inst);
        List<Userdata> userList = cs.userSelect(ud);
        model.addAttribute("user", userList);
        model.addAttribute("info", userinfo);

        // 2) 상용구/명함/발신번호
        SmsTemplate st = new SmsTemplate();
        st.setInst(inst);
        List<SmsTemplate> smstemplate = ss.SelectTemplateView(st);
        List<Card> card = cs.SelectCard(inst);
        model.addAttribute("smstemplate", smstemplate);
        model.addAttribute("card", card);

        Counsel_phone cp = new Counsel_phone();
        cp.setInst(inst);
        List<Counsel_phone> phoneList = cs.selectPhone(cp);
        log.info("[populateCommon] inst={}, phoneList.size={}", inst, phoneList == null ? null : phoneList.size());
        if (phoneList != null) {
            for (Counsel_phone p : phoneList) {
                if (p == null)
                    continue;
                log.info("[populateCommon] phone row id={}, name='{}', num='{}'",
                        p.getId(), p.getPhone_name(), p.getPhone_num());
            }
        }
        model.addAttribute("ph", phoneList);
        List<Map<String, String>> phOptions = phoneList == null ? Collections.emptyList()
                : phoneList.stream()
                        .filter(Objects::nonNull)
                        .map(p -> {
                            String num = Optional.ofNullable(p.getPhone_num()).map(String::trim).orElse("");
                            String name = Optional.ofNullable(p.getPhone_name()).map(String::trim).orElse("");
                            if (num.isEmpty() || "null".equalsIgnoreCase(num))
                                return null;
                            if (name.isEmpty() || "null".equalsIgnoreCase(name))
                                name = "미지정";
                            Map<String, String> m = new HashMap<>();
                            m.put("value", num);
                            m.put("text", "(" + name + ") " + num);
                            return m;
                        })
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
        model.addAttribute("phOptions", phOptions);

        // 3) 카테고리/필드매핑
        Map<String, Object> categoryDataMap = cs.getCategoryData(inst);
        model.addAttribute("categoryData", categoryDataMap.get("categoryData"));
        model.addAttribute("fieldTypeMapping", categoryDataMap.get("fieldTypeMapping"));
        model.addAttribute("fieldOptionsMapping", categoryDataMap.get("fieldOptionsMapping"));
    }

    /** UA로 간단한 모바일 판별 */
    private boolean isMobile(HttpServletRequest req) {
        String ua = req.getHeader("User-Agent");
        if (ua == null)
            return false;
        return ua.matches(".*(Mobile|Android|iPhone|iPad|iPod|IEMobile|BlackBerry|Opera Mini).*");
    }

    /** 신규 페이지 (빈 폼) */
    @GetMapping({ "counsel/admission-pledge", "/counsel/admission-pledge" })
    public String counselAdmissionPledge(
            @RequestParam(value = "csIdx", required = false) Integer csIdxParam,
            @RequestParam(value = "draftKey", required = false) String draftKey,
            @RequestParam(value = "returnUrl", required = false) String returnUrl,
            @RequestParam(value = "standalone", defaultValue = "false") boolean standalone,
            @RequestParam(value = "docType", defaultValue = "입원서약서") String docType,
            @RequestParam(value = "patientName", required = false) String patientName,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "birth", required = false) String birth,
            @RequestParam(value = "chartNo", required = false) String chartNo,
            @RequestParam(value = "room", required = false) String room,
            @RequestParam(value = "phone", required = false) String phone,
            Model model,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) {
            return "redirect:/login";
        }
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_ADMISSION_PLEDGE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "입원서약서 기능이 비활성화되었습니다.");
        }

        int csIdx = csIdxParam == null ? 0 : csIdxParam;
        if (csIdx == 0 && standalone) {
            csIdx = cs.nextStandaloneAdmissionPledgeCsIdx(inst, safeString(docType).trim());
            if (csIdx == 0) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "입원서약서 문서번호를 생성하지 못했습니다.");
            }
        }
        Map<String, Object> admissionPledge = csIdx != 0
                ? Optional.ofNullable(cs.getAdmissionPledge(inst, csIdx)).orElse(Collections.emptyMap())
                : Collections.emptyMap();

        String storedPatientName = safeObjectString(admissionPledge.get("patient_name"));
        String storedPatientPhone = safeObjectString(admissionPledge.get("patient_phone"));
        String storedPatientBirth = safeObjectString(admissionPledge.get("patient_birth"));
        String storedChartNo = safeObjectString(admissionPledge.get("chart_no"));
        String storedRoom = safeObjectString(admissionPledge.get("room"));

        String effectiveName    = !storedPatientName.isBlank() ? storedPatientName : safeString(patientName).trim();
        String effectiveRoom    = !storedRoom.isBlank() ? storedRoom : safeString(room).trim();
        String effectiveChartNo = !storedChartNo.isBlank() ? storedChartNo : safeString(chartNo).trim();
        String effectiveBirth   = !storedPatientBirth.isBlank() ? storedPatientBirth : safeString(birth).trim();
        String effectivePhone   = !storedPatientPhone.isBlank() ? storedPatientPhone : safeString(phone).trim();

        String savedDocType = safeObjectString(admissionPledge.get("document_type"));
        String effectiveDocType = !savedDocType.isBlank() ? savedDocType
                : (safeString(docType).trim().isBlank() ? "입원서약서" : safeString(docType).trim());

        model.addAttribute("inst", inst);
        model.addAttribute("csIdx", csIdx);
        model.addAttribute("draftKey", safeString(draftKey).trim());
        model.addAttribute("returnUrl", normalizeInternalReturnUrl(returnUrl));
        model.addAttribute("docType", effectiveDocType);
        model.addAttribute("patientName", effectiveName);
        model.addAttribute("gender", safeString(gender).trim());
        model.addAttribute("birth", effectiveBirth);
        model.addAttribute("chartNo", effectiveChartNo);
        model.addAttribute("room", effectiveRoom);
        model.addAttribute("phone", effectivePhone);
        // 항상 활성 템플릿(또는 DEFAULT)을 사용해 신규/기존 진입 모두 동일한 레이아웃을 보장.
        // 사용자 입력값은 별도 컬럼(guardian_name 등)에서 fieldValues로 채워넣음.
        String activeTemplate = cs.getActivePledgeTemplateContent(inst, docType);
        String pledgeTemplateContent = (activeTemplate != null && !activeTemplate.isBlank())
                ? activeTemplate
                : DEFAULT_PLEDGE_TEMPLATE_CONTENT;

        java.util.Map<String, String> fieldValues = new java.util.LinkedHashMap<>();
        fieldValues.put("환자명",         effectiveName);
        fieldValues.put("생년월일",        effectiveBirth);
        fieldValues.put("환자 연락처",     effectivePhone);
        fieldValues.put("병실",           effectiveRoom);
        fieldValues.put("차트번호",        effectiveChartNo);
        fieldValues.put("주보호자 성명",   safeObjectString(admissionPledge.get("guardian_name")));
        fieldValues.put("주보호자 연락처", safeObjectString(admissionPledge.get("guardian_phone")));
        fieldValues.put("주보호자 관계",   safeObjectString(admissionPledge.get("guardian_relation")));
        fieldValues.put("주보호자 주소",   safeObjectString(admissionPledge.get("guardian_addr")));
        fieldValues.put("부보호자 성명",   safeObjectString(admissionPledge.get("sub_guardian_name")));
        fieldValues.put("부보호자 연락처", safeObjectString(admissionPledge.get("sub_guardian_phone")));
        fieldValues.put("부보호자 관계",   safeObjectString(admissionPledge.get("sub_guardian_relation")));
        fieldValues.put("부보호자 주소",   safeObjectString(admissionPledge.get("sub_guardian_addr")));
        for (java.util.Map.Entry<String, String> entry : fieldValues.entrySet()) {
            if (!entry.getValue().isBlank()) {
                pledgeTemplateContent = pledgeTemplateContent.replace("{{" + entry.getKey() + "}}", entry.getValue());
            }
        }

        model.addAttribute("defaultAdmissionPledgeText", DEFAULT_ADMISSION_PLEDGE_TEXT);
        model.addAttribute("pledgeTemplateContent", pledgeTemplateContent);
        model.addAttribute("admissionPledge", admissionPledge);
        return "csm/counsel/admissionPledge";
    }

    @PostMapping({ "/api/admission-pledge/save", "api/admission-pledge/save" })
    @ResponseBody
    public Map<String, Object> apiAdmissionPledgeSave(
            @RequestBody Map<String, Object> body,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");

        int csIdx;
        try { csIdx = ((Number) body.getOrDefault("cs_idx", 0)).intValue(); }
        catch (ClassCastException e) { csIdx = 0; }
        if (csIdx == 0) return Map.of("ok", false, "error", "cs_idx가 필요합니다.");

        java.util.function.Function<String, String> str =
            k -> String.valueOf(body.getOrDefault(k, "")).trim();
        java.util.function.Function<String, String> yn =
            k -> "Y".equalsIgnoreCase(str.apply(k)) ? "Y" : "N";

        String signatureData = normalizeSignatureData(str.apply("signature_data"));
        String pageInkData   = normalizePageInkData(str.apply("page_ink_data"));

        Map<String, Object> pledge = new HashMap<>();
        pledge.put("patient_name",          str.apply("patient_name"));
        pledge.put("patient_phone",         str.apply("patient_phone"));
        pledge.put("patient_birth",         str.apply("patient_birth"));
        pledge.put("room",                  str.apply("room"));
        pledge.put("chart_no",              str.apply("chart_no"));
        pledge.put("agreed_yn",             yn.apply("agreed_yn"));
        pledge.put("signer_name",           str.apply("signer_name"));
        pledge.put("signer_relation",       str.apply("signer_relation"));
        pledge.put("guardian_name",         str.apply("guardian_name"));
        pledge.put("guardian_relation",     str.apply("guardian_relation"));
        pledge.put("guardian_addr",         str.apply("guardian_addr"));
        pledge.put("guardian_phone",        str.apply("guardian_phone"));
        pledge.put("guardian_cost_yn",      yn.apply("guardian_cost_yn"));
        pledge.put("sub_guardian_name",     str.apply("sub_guardian_name"));
        pledge.put("sub_guardian_relation", str.apply("sub_guardian_relation"));
        pledge.put("sub_guardian_addr",     str.apply("sub_guardian_addr"));
        pledge.put("sub_guardian_phone",    str.apply("sub_guardian_phone"));
        pledge.put("sub_guardian_cost_yn",  yn.apply("sub_guardian_cost_yn"));
        pledge.put("signed_at",             str.apply("signed_at"));
        pledge.put("pledge_text",           str.apply("pledge_text"));
        pledge.put("signature_data",        signatureData);
        pledge.put("page_ink_data",         pageInkData);
        String docTypeBody = str.apply("document_type");
        pledge.put("document_type",         docTypeBody.isBlank() ? "입원서약서" : docTypeBody);
        cs.upsertAdmissionPledge(inst, csIdx, pledge);
        return Map.of("ok", true, "csIdx", csIdx);
    }

    @GetMapping(value = { "api/pledge-templates", "/api/pledge-templates" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> apiListPledgeTemplates(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        return Map.of("ok", true, "templates", cs.listPledgeTemplates(inst),
                "docTypes", cs.listPledgeDocTypes(inst),
                "defaultContent", DEFAULT_PLEDGE_TEMPLATE_CONTENT);
    }

    @PostMapping(value = { "api/pledge-templates", "/api/pledge-templates" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> apiSavePledgeTemplate(
            @RequestBody Map<String, Object> body, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");

        Long id = null;
        Object idRaw = body.get("id");
        if (idRaw instanceof Number) id = ((Number) idRaw).longValue();
        String name = safeObjectString(body.get("name"));
        String content = safeObjectString(body.get("content"));
        String docType = safeObjectString(body.get("docType"));
        boolean activate = Boolean.TRUE.equals(body.get("activate"))
                || "true".equalsIgnoreCase(safeObjectString(body.get("activate")));

        if (content.isBlank()) return Map.of("ok", false, "error", "내용이 비어 있습니다.");
        long savedId = cs.savePledgeTemplate(inst, id, name, content, docType, activate);
        if (savedId == 0) return Map.of("ok", false, "error", "저장에 실패했습니다.");
        return Map.of("ok", true, "id", savedId,
                "templates", cs.listPledgeTemplates(inst),
                "docTypes", cs.listPledgeDocTypes(inst));
    }

    @DeleteMapping(value = { "api/pledge-templates/{id}", "/api/pledge-templates/{id}" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> apiDeletePledgeTemplate(
            @PathVariable("id") long id, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        return cs.deletePledgeTemplate(inst, id)
                ? Map.of("ok", true, "templates", cs.listPledgeTemplates(inst),
                        "docTypes", cs.listPledgeDocTypes(inst))
                : Map.of("ok", false, "error", "삭제할 항목을 찾지 못했습니다.");
    }

    @PutMapping(value = { "api/pledge-templates/{id}/activate", "/api/pledge-templates/{id}/activate" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> apiActivatePledgeTemplate(
            @PathVariable("id") long id, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        return cs.activatePledgeTemplate(inst, id)
                ? Map.of("ok", true, "templates", cs.listPledgeTemplates(inst),
                        "docTypes", cs.listPledgeDocTypes(inst))
                : Map.of("ok", false, "error", "활성화할 항목을 찾지 못했습니다.");
    }

    @PostMapping(value = { "api/pledge-templates/deactivate-all", "/api/pledge-templates/deactivate-all" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> apiDeactivateAllPledgeTemplates(
            @RequestParam(value = "docType", defaultValue = "") String docType,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        cs.deactivateAllPledgeTemplates(inst, docType.isBlank() ? null : docType);
        return Map.of("ok", true, "templates", cs.listPledgeTemplates(inst),
                "docTypes", cs.listPledgeDocTypes(inst));
    }

    @GetMapping({ "documents", "/documents" })
    @PreAuthorize("hasAuthority('COUNSEL_LOG:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public ModelAndView documentManagementPage(
            @RequestParam(value = "q", defaultValue = "") String keyword,
            HttpSession session,
            HttpServletRequest request) {
        ModelAndView mv = new ModelAndView();
        String inst = ensureInst(session);
        if (inst == null) return new ModelAndView("redirect:/login");
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_ADMISSION_PLEDGE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "입원서약서 기능이 비활성화되었습니다.");
        }

        mv.addObject("rows", buildAdmissionPledgeDocumentRows(inst, keyword, 500));
        mv.addObject("keyword", safeString(keyword).trim());
        mv.addObject("pledgeTemplates", cs.listPledgeTemplates(inst));
        mv.addObject("pledgeDocTypes", cs.listPledgeDocTypes(inst));
        mv.addObject("defaultPledgeTemplateContent", DEFAULT_PLEDGE_TEMPLATE_CONTENT);
        mv.addObject("documentsReturnUrl", request.getContextPath() + "/documents");
        mv.setViewName("design/document-management");
        return mv;
    }

    @GetMapping(value = { "api/documents/admission-pledges", "/api/documents/admission-pledges" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> apiAdmissionPledgeDocuments(
            @RequestParam(value = "q", defaultValue = "") String keyword,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_ADMISSION_PLEDGE)) {
            return Map.of("ok", false, "error", "입원서약서 기능이 비활성화되었습니다.");
        }
        return Map.of("ok", true, "rows", buildAdmissionPledgeDocumentRows(inst, keyword, 300));
    }

    @PostMapping(value = { "api/documents/admission-pledges/link", "/api/documents/admission-pledges/link" }, produces = "application/json;charset=UTF-8")
    @ResponseBody
    public Map<String, Object> apiLinkAdmissionPledge(
            @RequestBody Map<String, Object> body,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        if (!isModuleEnabled(inst, ModuleFeatureService.FEATURE_ADMISSION_PLEDGE)) {
            return Map.of("ok", false, "error", "입원서약서 기능이 비활성화되었습니다.");
        }

        int sourceCsIdx = parseIntBody(body.get("sourceCsIdx"));
        int targetCsIdx = parseIntBody(body.get("targetCsIdx"));
        boolean replaceExisting = Boolean.TRUE.equals(body.get("replaceExisting"))
                || "true".equalsIgnoreCase(safeObjectString(body.get("replaceExisting")));
        if (sourceCsIdx == 0 || targetCsIdx <= 0) {
            return Map.of("ok", false, "error", "연결할 서약서와 현재 상담번호가 필요합니다.");
        }

        int updated = cs.linkAdmissionPledgeToCounsel(inst, sourceCsIdx, targetCsIdx, replaceExisting);
        if (updated == -2) {
            return Map.of("ok", false, "code", "TARGET_EXISTS", "error", "현재 상담에 이미 연결된 입원서약서가 있습니다.");
        }
        if (updated <= 0) {
            return Map.of("ok", false, "error", "입원서약서를 연결하지 못했습니다.");
        }
        return Map.of("ok", true);
    }

    private List<Map<String, Object>> buildAdmissionPledgeDocumentRows(String inst, String keyword, int limit) {
        String q = safeString(keyword).trim().toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rawRows = Optional.ofNullable(cs.listAdmissionPledgeDocuments(inst, limit))
                .orElse(Collections.emptyList());
        List<Map<String, Object>> rows = new ArrayList<>();

        for (Map<String, Object> raw : rawRows) {
            if (raw == null) continue;
            int csIdx = parseIntBody(raw.get("cs_idx"));
            String patientName = safeObjectString(raw.get("cs_col_01"));
            if (isLikelyHex(patientName)) {
                try {
                    String decrypted = mysqlAesDecryptHexToUtf8(patientName, aesKey);
                    if (decrypted != null) patientName = decrypted;
                } catch (Exception ignore) {
                    patientName = "";
                }
            }
            if (patientName.isBlank()) {
                patientName = safeObjectString(raw.get("patient_name"));
            }

            List<Guardian> guardians = Optional.ofNullable(cs.getGuardiansById(inst, csIdx))
                    .orElse(Collections.emptyList());
            String guardianName = safeObjectString(raw.get("guardian_name"));
            String guardianPhone = safeObjectString(raw.get("guardian_phone"));
            if (!guardians.isEmpty()) {
                Guardian first = guardians.stream().filter(Objects::nonNull).findFirst().orElse(null);
                if (first != null) {
                    guardianName = safeString(first.getName()).trim().isEmpty() ? guardianName : safeString(first.getName()).trim();
                    guardianPhone = safeString(first.getContact_number()).trim().isEmpty() ? guardianPhone : safeString(first.getContact_number()).trim();
                }
            }
            if (isLikelyHex(guardianName)) {
                try {
                    String decrypted = mysqlAesDecryptHexToUtf8(guardianName, aesKey);
                    if (decrypted != null) guardianName = decrypted;
                } catch (Exception ignore) {
                    guardianName = "";
                }
            }
            if (isLikelyHex(guardianPhone)) {
                try {
                    String decrypted = mysqlAesDecryptHexToUtf8(guardianPhone, aesKey);
                    if (decrypted != null) guardianPhone = decrypted;
                } catch (Exception ignore) {
                    guardianPhone = "";
                }
            }

            String signerName = safeObjectString(raw.get("signer_name"));
            String signedAt = safeObjectString(raw.get("signed_at"));
            String updatedAt = safeObjectString(raw.get("updated_at"));
            String createdAt = safeObjectString(raw.get("created_at"));
            String searchBlob = String.join(" ",
                    String.valueOf(csIdx),
                    patientName,
                    guardianName,
                    guardianPhone,
                    signerName,
                    safeObjectString(raw.get("patient_phone")),
                    safeObjectString(raw.get("patient_birth")),
                    safeObjectString(raw.get("chart_no")),
                    safeObjectString(raw.get("room")),
                    safeObjectString(raw.get("cs_col_03")),
                    safeObjectString(raw.get("cs_col_16")),
                    safeObjectString(raw.get("cs_col_17")),
                    safeObjectString(raw.get("cs_col_19"))).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !searchBlob.contains(q)) {
                continue;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("csIdx", csIdx);
            row.put("linked", csIdx > 0);
            String docTypeVal = safeObjectString(raw.get("document_type"));
            row.put("documentType", docTypeVal.isBlank() ? "입원서약서" : docTypeVal);
            row.put("patientName", patientName);
            String birth = safeObjectString(raw.get("cs_col_03"));
            row.put("birth", !birth.isBlank() ? birth : safeObjectString(raw.get("patient_birth")));
            row.put("guardianName", guardianName);
            row.put("guardianPhone", guardianPhone);
            row.put("signerName", signerName);
            row.put("signedAt", signedAt);
            row.put("updatedAt", !updatedAt.isBlank() ? updatedAt : createdAt);
            row.put("counselDate", safeObjectString(raw.get("cs_col_16")));
            row.put("counselor", safeObjectString(raw.get("cs_col_17")));
            row.put("status", "Y".equalsIgnoreCase(safeObjectString(raw.get("signed_yn"))) ? "서명완료" : "작성중");
            row.put("counselResult", safeObjectString(raw.get("cs_col_19")));
            rows.add(row);
        }
        return rows;
    }

    private int parseIntBody(Object value) {
        if (value == null) return 0;
        if (value instanceof Number number) return number.intValue();
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String safeObjectString(Object value) {
        if (value == null) return "";
        return String.valueOf(value).trim();
    }

    /** 템플릿 인라인 스크립트로 내려보낼 JSON. 실패해도 화면이 죽지 않게 빈 객체로 대체한다. */
    private String writeJsonOrEmptyObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            log.warn("json serialize failed for {}", value == null ? "null" : value.getClass(), e);
            return "{}";
        }
    }

    /** 신규 페이지 (빈 폼) */
    @GetMapping({ "counsel/new", "/counsel/new" })
    public String counselNew(
            @RequestParam(value = "reservationId", required = false) Long reservationId) {
        // Legacy counsel form retired — /counsel/inpatient is the live replacement.
        return (reservationId != null && reservationId > 0)
                ? "redirect:/counsel/inpatient?reservationId=" + reservationId
                : "redirect:/counsel/inpatient";
    }

    /** 기존 데이터 로딩(수정/상세) */
    @GetMapping({ "counsel/new/{cs_idx}", "/counsel/new/{cs_idx}" })
    public String counselLog(@PathVariable("cs_idx") int csIdx) {
        // Legacy counsel form retired — /counsel/inpatient is the live replacement.
        return "redirect:/counsel/inpatient?cs_idx=" + csIdx;
    }

    @GetMapping({ "getGuardianData", "/getGuardianData", "csm/getGuardianData", "/csm/getGuardianData" })
    @ResponseBody
    public List<CounselLogGuardian> getGuardianData(@RequestParam("logIdx") int logIdx, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null || logIdx <= 0) {
            return Collections.emptyList();
        }
        try {
            return Optional.ofNullable(cs.getCounselLogGuardianByLogIdx(inst, logIdx))
                    .orElse(Collections.emptyList());
        } catch (Exception e) {
            log.warn("[getGuardianData] load fail inst={}, logIdx={}, err={}", inst, logIdx, e.toString());
            return Collections.emptyList();
        }
    }

    @GetMapping({ "counsel/log/detail", "/counsel/log/detail", "csm/counsel/log/detail", "/csm/counsel/log/detail" })
    @ResponseBody
    public Map<String, Object> getCounselLogDetail(@RequestParam("logIdx") int logIdx, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null || logIdx <= 0) {
            return Map.of("result", "0", "message", "invalid request");
        }
        try {
            CounselLog logRow = cs.getCounselLogByIdx(inst, logIdx);
            if (logRow == null) {
                return Map.of("result", "0", "message", "log not found");
            }

            normalizeCounselLog(logRow);

            Map<String, Object> payload = new HashMap<>();
            payload.put("idx", logRow.getIdx());
            payload.put("cs_idx", logRow.getCs_idx());
            payload.put("name", safeString(logRow.getName()));
            payload.put("counsel_content", safeString(logRow.getCounsel_content()));
            payload.put("counsel_method", safeString(logRow.getCounsel_method()));
            payload.put("counsel_result", safeString(logRow.getCounsel_result()));
            payload.put("counsel_name", safeString(logRow.getCounsel_name()));
            payload.put("counsel_at", safeString(logRow.getCounsel_at()));
            payload.put("created_at",
                    logRow.getCreated_at() == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(logRow.getCreated_at()));

            Map<String, Object> response = new HashMap<>();
            response.put("result", "1");
            response.put("log", payload);
            return response;
        } catch (Exception e) {
            log.warn("[getCounselLogDetail] load fail inst={}, logIdx={}, err={}", inst, logIdx, e.toString());
            return Map.of("result", "0", "message", "load fail");
        }
    }

    // ================== 헬퍼 ==================
    static final class VState {
        boolean checkbox;
        boolean radio;
        String select; // 선택값
        String text; // 최종 텍스트 후보
    }

    private Map<String, String> buildValueMap(
            CounselData data,
            List<Category1WithSubcategoriesAndOptions> categoryData,
            Map<String, String> fieldTypeMapping,
            Map<String, List<Category3>> fieldOptionsMapping) {

        Map<String, String> out = new HashMap<>();
        if (data == null)
            return out;

        List<CounselDataEntry> entries = data.getEntries();
        if (entries == null || entries.isEmpty())
            return out;

        // 널가드
        if (categoryData == null)
            categoryData = List.of();
        if (fieldTypeMapping == null)
            fieldTypeMapping = Map.of();

        // fieldKey -> 옵션라벨 집합, fieldKey -> 서브카테고리 라벨
        Map<String, Set<String>> optionLabels = new HashMap<>();
        Map<String, String> subLabels = new HashMap<>();

        for (var c1w : categoryData) {
            if (c1w == null || c1w.getCategory1() == null)
                continue;
            var c1 = c1w.getCategory1();
            var subs = c1w.getSubcategories();
            if (subs == null)
                continue;

            for (var c2w : subs) {
                if (c2w == null || c2w.getCategory2() == null)
                    continue;
                var c2 = c2w.getCategory2();

                String fieldKey = "field_" + c1.getCc_col_01() + "_" + c2.getCc_col_01();
                subLabels.put(fieldKey, c2.getCc_col_02()); // 서브카테고리 라벨(예: "말기암(암명)")

                var opts = c2w.getOptions();
                // split each option's cc_col_03 (never the joined CSV) so saved-value
                // text extraction matches individual option tokens, not "a,b,c"
                Set<String> labels = new java.util.LinkedHashSet<>(
                        buildSelectOptions(opts, c2.getCc_col_02()));
                optionLabels.put(fieldKey, labels);
            }
        }

        for (var e : entries) {
            if (e == null)
                continue;

            String base = "field_" + e.getCategory_id() + "_" + e.getSubcategory_id();
            String type = fieldTypeMapping.getOrDefault(base, "");
            String val = e.getValue();

            if (type.contains("checkbox"))
                out.put(base + "_checkbox", "on");
            if (type.contains("radio"))
                out.put(base + "_radio", "on");
            if (type.contains("select")) {
                // checkbox 엔트리의 값(subcategory 라벨)이 _select에 오염되는 것 방지
                // select 옵션에서 subcategory 라벨은 제외되므로, 해당 값은 checkbox에서 온 것
                String subLbl = subLabels.get(base);
                boolean isCheckboxValue = subLbl != null && subLbl.trim().equals(val == null ? "" : val.trim());
                if (!isCheckboxValue) {
                    out.put(base + "_select", (val == null ? "" : val));
                }
            }

            if (type.contains("text") && val != null && !val.isBlank()) {
                var labels = optionLabels.getOrDefault(base, java.util.Collections.emptySet());
                var c2Lbl = subLabels.get(base);

                String extracted = extractUserText(val, labels, c2Lbl);
                if (extracted != null && !extracted.isBlank()) {
                    String key = base + "_text";
                    String prev = out.get(key);
                    // 여러 행이 있을 수 있으니, 기존보다 더 “의미 있는” 값이면 갱신(간단히 빈 값이면 교체)
                    if (prev == null || prev.isBlank() || extracted.length() > prev.length()) {
                        out.put(key, extracted);
                    }
                }
            }
        }

        log.debug("fieldTypeMapping size={}", fieldTypeMapping.size());
        log.debug("optionLabels size={}", optionLabels.size());
        log.debug("valueMap size={}", out.size());
        return out;
    }

    /** "라벨|사용자입력" / "사용자입력|라벨" / "라벨" 등에서 사용자 입력만 추출 */
    private static String extractUserText(String raw, java.util.Set<String> optLabels, String c2Label) {
        if (raw == null)
            return null;
        String s = raw.trim();
        if (s.isEmpty())
            return null;

        // 라벨 집합(옵션 라벨 + 서브카테고리 라벨)
        java.util.Set<String> labels = new java.util.HashSet<>(optLabels != null ? optLabels : java.util.Set.of());
        if (c2Label != null && !c2Label.isBlank())
            labels.add(c2Label.trim());

        String[] parts = s.split("\\|");
        for (String part : parts) {
            String p = part == null ? "" : part.trim();
            if (!p.isEmpty() && !labels.contains(p)) {
                return p; // ← 라벨이 아닌 토큰 = 사용자 입력
            }
        }
        // ★ 변경 포인트: 모든 토큰이 라벨이면 null 반환(= text 표시 안 함)
        return null;
    }

    private Userdata ensureUserInfo(HttpSession session, String inst) {
        Userdata userinfo = (Userdata) session.getAttribute("userInfo");
        if (userinfo != null)
            return userinfo;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            String username = auth.getName(); // 로그인 아이디
            // 💡 inst는 ensureInst(session)로 확보했으니 그대로 사용
            Userdata reloaded = cs.loadUserInfo(inst, username);
            if (reloaded != null) {
                session.setAttribute("userInfo", reloaded);
            }
            return reloaded;
        }
        return null;
    }

    private void populateModuleFeatureModel(Model model, String inst) {
        Map<String, Boolean> featureStates = moduleFeatureService.getFeatureStateMap(inst);
        model.addAttribute("moduleRoomBoardEnabled",
                Boolean.TRUE.equals(featureStates.get(ModuleFeatureService.FEATURE_ROOM_BOARD)));
        model.addAttribute("moduleCounselAudioEnabled",
                Boolean.TRUE.equals(featureStates.get(ModuleFeatureService.FEATURE_COUNSEL_AUDIO)));
        model.addAttribute("moduleAdmissionPledgeEnabled",
                Boolean.TRUE.equals(featureStates.get(ModuleFeatureService.FEATURE_ADMISSION_PLEDGE)));
        model.addAttribute("moduleCounselFileEnabled",
                Boolean.TRUE.equals(featureStates.get(ModuleFeatureService.FEATURE_COUNSEL_FILE)));
        model.addAttribute("clovaSpeechConfigured", isClovaSpeechConfigured());
        model.addAttribute("openAiConfigured", isOpenAiConfigured());
    }

    private boolean isClovaSpeechConfigured() {
        return !resolveClovaInvokeEndpoint().isBlank() && !safeString(clovaSecretKey).trim().isBlank();
    }

    private boolean isOpenAiConfigured() {
        return !safeString(openAiApiKey).trim().isBlank();
    }

    /** 세션에 inst가 없으면 인증정보에서 복구 시도 */
    private String ensureInst(HttpSession session) {
        Object v = session.getAttribute("inst");
        if (v instanceof String s && !s.isBlank())
            return s;

        var ctx = SecurityContextHolder.getContext();
        if (ctx == null)
            return null;

        var auth = ctx.getAuthentication();
        if (auth == null)
            return null;

        String inst = null;
        Object details = auth.getDetails();
        if (details instanceof InstDetails id) {
            inst = id.normalized(); // ← 여기!
        }

        if (inst != null && !inst.isBlank()) {
            session.setAttribute("inst", inst);
            return inst;
        }
        return null;
    }

    private boolean isCoreInst(String inst) {
        return inst != null && "core".equalsIgnoreCase(inst.trim());
    }

    private boolean isModuleEnabled(String inst, String featureCode) {
        return moduleFeatureService.isEnabled(inst, featureCode);
    }

    private ResponseEntity<Map<String, Object>> featureDisabledResponse(String message) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "success", false,
                "message", message));
    }

    private String loginRedirectPath(HttpServletRequest request) {
        String contextPath = request != null ? request.getContextPath() : "";
        if (contextPath == null || contextPath.isBlank() || "/".equals(contextPath)) {
            return "/login";
        }
        return contextPath + "/login";
    }

    private int parseIntSafely(Object value, int defaultValue) {
        if (value == null)
            return defaultValue;
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private long parseLongSafely(Object value, long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String normalizeCoreNoticeStatusParam(String status, boolean allowAll) {
        String raw = safeString(status).trim();
        if (raw.isEmpty()) {
            return allowAll ? "ALL" : "DRAFT";
        }
        String upper = raw.toUpperCase(Locale.ROOT);
        if (allowAll && ("ALL".equals(upper) || "전체".equals(raw))) {
            return "ALL";
        }
        if ("게시".equals(raw) || "PUBLISHED".equals(upper)) {
            return "PUBLISHED";
        }
        if ("보관".equals(raw) || "ARCHIVED".equals(upper)) {
            return "ARCHIVED";
        }
        return "DRAFT";
    }

    private String normalizeReservationStatusParam(String status, boolean allowAll) {
        String raw = safeString(status).trim();
        if (raw.isEmpty()) {
            return allowAll ? "ALL" : "RESERVED";
        }
        String upper = raw.toUpperCase(Locale.ROOT);
        if (allowAll && ("ALL".equals(upper) || "전체".equals(raw))) {
            return "ALL";
        }
        if ("접수".equals(raw) || "예약".equals(raw) || "RESERVED".equals(upper)) {
            return "RESERVED";
        }
        if ("입원상담연계".equals(raw) || "입원상담 연계".equals(raw)
                || "입원상담이관".equals(raw) || "입원상담 이관".equals(raw)
                || "완료".equals(raw) || "COMPLETED".equals(upper)) {
            return "COMPLETED";
        }
        if ("취소".equals(raw) || "CANCELLED".equals(upper) || "CANCELED".equals(upper)) {
            return "CANCELLED";
        }
        return "RESERVED";
    }

    private Map<String, Integer> countReservationStatus(List<CounselReservation> reservations) {
        LinkedHashMap<String, Integer> out = new LinkedHashMap<>();
        out.put("all", 0);
        out.put("reserved", 0);
        out.put("completed", 0);
        out.put("cancelled", 0);
        if (reservations == null || reservations.isEmpty()) {
            return out;
        }
        for (CounselReservation reservation : reservations) {
            if (reservation == null) {
                continue;
            }
            String status = normalizeReservationStatusParam(reservation.getStatus(), false);
            if ("RESERVED".equals(status)) {
                out.put("reserved", out.get("reserved") + 1);
            } else if ("COMPLETED".equals(status)) {
                out.put("completed", out.get("completed") + 1);
            } else if ("CANCELLED".equals(status)) {
                out.put("cancelled", out.get("cancelled") + 1);
            }
        }
        out.put("all", out.get("reserved") + out.get("completed") + out.get("cancelled"));
        return out;
    }

    private List<Map<String, Object>> listCounselReservationQueueItems(String inst) {
        List<CounselReservation> reservations = cs.listCounselReservations(inst, "RESERVED", 200);
        if (reservations != null) {
            reservations.sort(Comparator
                    .comparing((CounselReservation r) -> r == null || r.getPriority() == null ? 99 : r.getPriority())
                    .thenComparing(r -> r == null ? "" : safeString(r.getReserved_at()))
                    .thenComparing(r -> r == null || r.getId() == null ? Long.MAX_VALUE : r.getId()));
        }

        return (reservations == null ? Collections.<CounselReservation>emptyList() : reservations).stream()
                .filter(Objects::nonNull)
                .map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", r.getId());
                    m.put("prio", r.getPriority() != null ? r.getPriority() : 9);
                    m.put("name", safeString(r.getPatient_name()));
                    m.put("phone", safeString(r.getPatient_phone()));
                    m.put("time", safeString(r.getReserved_at()));
                    m.put("note", safeString(r.getCall_summary()));
                    return m;
                })
                .collect(Collectors.toList());
    }

    private String toDateTimeLocalValue(String raw) {
        String value = safeString(raw).trim();
        if (value.isEmpty()) {
            return "";
        }
        List<DateTimeFormatter> formatters = List.of(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
        for (DateTimeFormatter formatter : formatters) {
            try {
                LocalDateTime dt = LocalDateTime.parse(value, formatter);
                return dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
            } catch (DateTimeParseException ignore) {
            }
        }
        return "";
    }

    private String resolveReservationActor(String inst, HttpSession session) {
        Object userInfo = session != null ? session.getAttribute("userInfo") : null;
        if (userInfo instanceof Userdata user) {
            // us_col_12 = 이름, us_col_02 = 로그인 ID (이름 우선)
            String name = safeString(user.getUs_col_12()).trim();
            if (!name.isEmpty()) {
                return name;
            }
            String userId = safeString(user.getUs_col_02()).trim();
            if (!userId.isEmpty()) {
                return userId;
            }
        }
        Authentication auth = SecurityContextHolder.getContext() == null ? null
                : SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            String name = safeString(auth.getName()).trim();
            if (!name.isEmpty() && !"anonymousUser".equalsIgnoreCase(name)) {
                return name;
            }
        }
        String safeInst = safeString(inst).trim();
        return safeInst.isEmpty() ? "system" : safeInst + "_system";
    }

    private String resolveCounselorDisplayName(String inst, String savedCounselor, String actorName, Userdata currentUser) {
        String value = safeString(savedCounselor).trim();
        if (value.isEmpty()) {
            return actorName;
        }
        String currentUserId = currentUser == null ? "" : safeString(currentUser.getUs_col_02()).trim();
        String currentUserName = currentUser == null ? "" : safeString(currentUser.getUs_col_12()).trim();
        if (!currentUserId.isEmpty() && currentUserId.equals(value) && !currentUserName.isEmpty()) {
            return currentUserName;
        }
        Userdata counselorInfo = cs.loadUserInfo(inst, value);
        String counselorName = counselorInfo == null ? "" : safeString(counselorInfo.getUs_col_12()).trim();
        return counselorName.isEmpty() ? value : counselorName;
    }

    private String resolveNoticeUserId(HttpSession session) {
        Object userInfo = session != null ? session.getAttribute("userInfo") : null;
        if (userInfo instanceof Userdata user) {
            String userId = safeString(user.getUs_col_02()).trim();
            if (!userId.isEmpty()) {
                return userId;
            }
        }
        Authentication auth = SecurityContextHolder.getContext() == null ? null
                : SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            String name = safeString(auth.getName()).trim();
            if (!name.isEmpty() && !"anonymousUser".equalsIgnoreCase(name)) {
                return name;
            }
        }
        return "";
    }

    private Integer resolveNoticeUserIdx(HttpSession session) {
        Object userInfo = session != null ? session.getAttribute("userInfo") : null;
        if (userInfo instanceof Userdata user) {
            Integer userIdx = user.getUs_col_01();
            if (userIdx != null && userIdx > 0) {
                return userIdx;
            }
        }
        return null;
    }

    private String resolveNoticeActor(String inst, HttpSession session) {
        String userId = resolveNoticeUserId(session);
        if (!userId.isBlank()) {
            return userId;
        }
        String safeInst = safeString(inst).trim();
        return safeInst.isBlank() ? "core_system" : safeInst + "_system";
    }

    private Map<String, Object> toReservationLink(CounselReservation reservation) {
        if (reservation == null || reservation.getId() == null || reservation.getId() <= 0) {
            return Collections.emptyMap();
        }
        String status = normalizeReservationStatusParam(reservation.getStatus(), false);
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        out.put("id", reservation.getId());
        out.put("patientName", safeString(reservation.getPatient_name()));
        out.put("patientPhone", safeString(reservation.getPatient_phone()));
        out.put("guardianName", safeString(reservation.getGuardian_name()));
        out.put("reservedAt", safeString(reservation.getReserved_at()));
        out.put("priority", reservation.getPriority() == null ? 3 : reservation.getPriority());
        out.put("status", status);
        out.put("statusLabel", switch (status) {
            case "COMPLETED" -> "입원상담 연계";
            case "CANCELLED" -> "취소";
            default -> "접수";
        });
        out.put("url", "/counsel/reservation?status=ALL&reservationId=" + reservation.getId());
        return out;
    }

    private int parseBool01(Object value) {
        if (value == null)
            return 0;
        String s = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        if ("1".equals(s) || "true".equals(s) || "y".equals(s) || "on".equals(s))
            return 1;
        return 0;
    }

    private Integer parseNullableBool01(Object value) {
        if (value == null) {
            return null;
        }
        String s = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        if ("1".equals(s) || "true".equals(s) || "y".equals(s) || "on".equals(s)) {
            return 1;
        }
        if ("0".equals(s) || "false".equals(s) || "n".equals(s) || "off".equals(s)) {
            return 0;
        }
        return null;
    }

    private List<String> toStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                if (item == null) {
                    continue;
                }
                String s = String.valueOf(item).trim();
                if (!s.isBlank()) {
                    result.add(s);
                }
            }
            return result;
        }
        String raw = String.valueOf(value).trim();
        if (raw.isBlank()) {
            return List.of();
        }
        String[] parts = raw.split(",");
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            if (part == null) {
                continue;
            }
            String s = part.trim();
            if (!s.isBlank()) {
                result.add(s);
            }
        }
        return result;
    }

    private String readAsString(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            if (map.containsKey(key) && map.get(key) != null) {
                return String.valueOf(map.get(key));
            }
        }
        return "";
    }

    private Map<String, Object> normalizeCallbackPayload(Map<String, Object> payload) {
        Map<String, Object> normalized = new HashMap<>();
        if (payload == null || payload.isEmpty()) {
            return normalized;
        }
        for (Map.Entry<String, Object> e : payload.entrySet()) {
            String key = e.getKey();
            Object value = e.getValue();
            if (key == null) {
                continue;
            }
            normalized.putIfAbsent(key, value);
            normalized.putIfAbsent(key.toLowerCase(Locale.ROOT), value);
            if (value instanceof Map<?, ?> nested) {
                for (Map.Entry<?, ?> ne : nested.entrySet()) {
                    if (ne.getKey() == null) {
                        continue;
                    }
                    String nk = String.valueOf(ne.getKey());
                    normalized.putIfAbsent(nk, ne.getValue());
                    normalized.putIfAbsent(nk.toLowerCase(Locale.ROOT), ne.getValue());
                }
            }
        }
        return normalized;
    }

    /**
     * 레거시 경로(relaySendSms) 전용 refkey. 클라이언트가 보낸 refkey 는 전면 무시한다.
     * 신규 배치 경로는 SmsRefkey(MP-{inst}-{historyId}) 형식을 쓴다.
     */
    private String buildSmsRefkey(String inst) {
        String normalizedInst = inst == null ? "" : inst.replaceAll("[^A-Za-z0-9_]", "");
        String ts = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        int rnd = 1000 + (int) (Math.random() * 9000);
        return normalizedInst + ts + rnd;
    }

    private LocalDateTime resolveSmsReserveTime(Object sendtime) {
        if (sendtime == null || String.valueOf(sendtime).isBlank()) {
            return null;
        }
        try {
            long epochSeconds = Long.parseLong(String.valueOf(sendtime));
            Instant scheduledAt = Instant.ofEpochSecond(epochSeconds);
            if (!scheduledAt.isAfter(Instant.now().plusSeconds(60))) {
                return null;
            }
            return LocalDateTime.ofInstant(scheduledAt, ZoneId.systemDefault());
        } catch (Exception e) {
            return null;
        }
    }

    private Criteria templateCountCriteria(String inst) {
        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setKeyword("");
        return cri;
    }

    /**
     * 월별 청구 행. <b>단가를 전(錢) 단위로 받는다.</b>
     *
     * <p>double 로 곱하면 소수 단가에서 오차가 난다 (8.7 × 50 = 434.99999999999994).
     * 지금은 템플릿이 반올림해 화면 결과가 같지만 <b>보장이 아니라 우연이다.</b>
     */
    private List<Map<String, Object>> buildMonthlyBillingRows(
            List<Map<String, Object>> monthlyUsage,
            long smsUnitJeon,
            long lmsUnitJeon,
            long mmsUnitJeon) {
        if (monthlyUsage == null || monthlyUsage.isEmpty()) {
            return Collections.emptyList();
        }
        NumberFormat won = NumberFormat.getNumberInstance(Locale.KOREA);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> row : monthlyUsage) {
            int sms = numberToInt(row.get("sms"));
            int lms = numberToInt(row.get("lms"));
            int mms = numberToInt(row.get("mms"));
            long smsTotalJeon = JeonFormat.multiply(smsUnitJeon, sms);
            long lmsTotalJeon = JeonFormat.multiply(lmsUnitJeon, lms);
            long mmsTotalJeon = JeonFormat.multiply(mmsUnitJeon, mms);
            long totalJeon = smsTotalJeon + lmsTotalJeon + mmsTotalJeon;

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("month", Objects.toString(row.get("month"), ""));
            out.put("sms", sms);
            out.put("lms", lms);
            out.put("mms", mms);
            out.put("smsPrice", JeonFormat.toWonDecimal(smsUnitJeon));
            out.put("lmsPrice", JeonFormat.toWonDecimal(lmsUnitJeon));
            out.put("mmsPrice", JeonFormat.toWonDecimal(mmsUnitJeon));
            out.put("smsTotal", JeonFormat.toWonDecimal(smsTotalJeon));
            out.put("lmsTotal", JeonFormat.toWonDecimal(lmsTotalJeon));
            out.put("mmsTotal", JeonFormat.toWonDecimal(mmsTotalJeon));
            out.put("total", JeonFormat.toWonDecimal(totalJeon));
            // 표시는 그대로 원 단위 반올림이다 (기존 화면과 같게 유지).
            // 전 단위 정확도로 보여줄지는 별도 판단이다.
            out.put("totalText",
                    won.format(JeonFormat.toWonDecimal(totalJeon)
                            .setScale(0, java.math.RoundingMode.HALF_UP)) + "원");
            rows.add(out);
        }
        return rows;
    }

    /**
     * 단가 문자열 → 전. 파싱 실패·미설정이면 {@code 0}.
     *
     * <p>기존 {@code parseDouble()} 과 같은 동작이다 — 미설정 기관의 화면은
     * 계속 0원으로 보인다. <b>화면 금액을 바꾸지 않는다.</b>
     */
    private long unitJeonOrZero(String won) {
        Long jeon = JeonFormat.parseWonToJeon(won);
        return jeon == null ? 0L : jeon;
    }

    /**
     * 기관별 단가 수신 상태를 화면용으로 만든다 (CSM-2).
     *
     * <p>목록에 있는 <b>모든</b> 기관에 대해 항목을 만든다. 캐시에 없는 기관도
     * "수신 이력 없음" 으로 나와야 한다 — 행이 통째로 비면 그 기관만 화면이 달라져
     * <b>왜 다른지</b> 를 운영자가 추측하게 된다.
     */
    private Map<String, PriceSourcePresenter.View> buildPriceStatusView(List<Instdata> list) {
        Map<String, PlatformPriceCache.InstPriceStatus> raw =
                platformPriceCache == null ? Map.of() : platformPriceCache.statuses();
        Instant now = Instant.now();

        Map<String, PriceSourcePresenter.View> out = new LinkedHashMap<>();
        for (Instdata inst : list) {
            if (inst == null || inst.getId_col_03() == null) {
                continue;
            }
            String code = inst.getId_col_03();
            out.put(code, PriceSourcePresenter.of(raw.get(code), priceStaleMinutes, now));
        }
        return out;
    }

    private int numberToInt(Object value) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(Objects.toString(value, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private double parseDouble(String value) {
        if (value == null || value.isBlank()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /** Criteria 바인딩 & 검색 키워드 처리 */
    private void bindCriteria(
            Criteria cri, String inst, int page, int perPageNum,
            String dateRange, String startDate, String endDate, String status, String pathType,
            String searchType, String keyword, String end) {

        cri.setInst(inst);
        cri.setAesKey(aesKey);
        cri.setPage(page);
        cri.setPerPageNum(perPageNum);
        cri.setDateRange(nullToEmpty(dateRange));
        // custom 선택 시에만 startDate/endDate 사용 — 90일 등 preset이어도 폼에 이전 날짜가 남아있을 수 있어 무시
        if ("custom".equals(nullToEmpty(dateRange).trim())) {
            cri.setStartDate(normalizeDateParam(startDate));
            cri.setEndDate(normalizeDateParam(endDate));
        } else {
            cri.setStartDate("");
            cri.setEndDate("");
        }
        cri.setStatus(normalizeListFilterParam(status));
        cri.setPathType(normalizeListFilterParam(pathType));
        cri.setSearchType(nullToEmpty(searchType));
        cri.setKey(nullToEmpty(keyword)); // 기존 코드 호환: setKey 사용하더라도 아래 setKeyword가 최종 적용

        // 검색어 처리
        if (keyword == null || keyword.trim().isEmpty()) {
            cri.setKeyword(null);
            cri.setKeywordBytes(null);
            log.debug("검색어 없음 → 키워드 조건 제외");
        } else if ("phone".equals(searchType)) {
            // 자릿수 제한 없이 부분검색: 숫자만 남겨 정규화 비교하고, 입력한 그대로의
            // 해시는 정확일치 경로로 함께 넘긴다. 이전에는 4자리가 아니면 해시 정확일치만
            // 시도해서 8자리·앞자리 같은 부분 입력이 항상 0건이었다.
            String digits = keyword.replaceAll("[^0-9]", "");
            cri.setKeyword(digits.isEmpty() ? keyword.trim() : digits);
            cri.setKeywordBytes(hashSHA256(keyword));
        } else if ("patient".equals(searchType) || "guardian".equals(searchType)) {
            // 환자/보호자 이름 SHA-256
            cri.setKeywordBytes(hashSHA256(keyword));
            cri.setKeyword(keyword);
        } else if ("counselor".equals(searchType) || "content".equals(searchType)) {
            // 그대로 전달
            cri.setKeyword(keyword);
            cri.setKeywordBytes(null);
        } else {
            // 일반 LIKE
            cri.setKeyword(keyword);
            cri.setKeywordBytes(null);
        }

        cri.setEnd(end);
    }

    private String normalizeListFilterParam(String value) {
        String normalized = nullToEmpty(value).trim();
        if (normalized.isBlank()) {
            return "all";
        }
        return normalized;
    }

    private String normalizeDateParam(String value) {
        String normalized = nullToEmpty(value).trim();
        if (normalized.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return normalized;
        }
        return "";
    }

    /** 목록 후처리: 복호화 + 기관별 마스킹 */
    /**
     * 목록 후처리: 복호화 + 기관별 마스킹
     * - cs_col_01: VARBINARY → (VO에 byte[] 존재 시) 바이트 직복호화 우선, 아니면 HEX 문자열 복호화
     * - guardians.name/contact_number: HEX로 들어오면 복호화 시도
     */
    private void postProcessDecryptAndMask(List<CounselData> list, String inst, String searchType, String keyword) {
        if (list == null || list.isEmpty())
            return;

        int decFail = 0;

        for (CounselData cd : list) {
            if (cd == null)
                continue;

            // --- 1) 환자명 ---
            try {
                boolean replaced = false;

                // 1-1) raw 바이트가 매핑돼 있으면 우선 사용 (VO에 byte[] cs_col_01_raw 추가되어 있어야 함)
                // getCs_col_01_raw()가 없다면 이 블록은 건너뛴다.
                try {
                    Method rawGetter = cd.getClass().getMethod("getCs_col_01_raw");
                    Object rawObj = rawGetter.invoke(cd);
                    if (rawObj instanceof byte[] raw && raw.length > 0) {
                        String plain = decryptBytesAES(raw, aesKey);
                        if (plain != null) {
                            cd.setCs_col_01(plain);
                            replaced = true;
                        }
                    }
                } catch (NoSuchMethodException ignore) {
                    // VO에 raw가 없으면 무시
                } catch (Exception e) {
                    decFail++;
                    log.debug("[{}] decrypt raw bytes fail: {}", inst, e.toString());
                }

                // 1-2) raw가 없거나 실패한 경우: HEX 텍스트로 판단되면 복호화
                if (!replaced) {
                    String p = cd.getCs_col_01();
                    if (isLikelyHex(p)) {
                        String dec = mysqlAesDecryptHexToUtf8(p, aesKey);
                        if (dec != null) {
                            cd.setCs_col_01(dec);
                            replaced = true;
                        }
                    }
                }
                // replaced=false면 원본 유지
            } catch (Exception e) {
                decFail++;
            }

            // --- 2) 보호자 목록 ---
            if (cd.getGuardians() != null) {
                for (Guardian g : cd.getGuardians()) {
                    if (g == null)
                        continue;

                    // name
                    String gn = g.getName();
                    if (isLikelyHex(gn)) {
                        try {
                            String dec = mysqlAesDecryptHexToUtf8(gn, aesKey);
                            if (dec != null)
                                g.setName(dec);
                        } catch (Exception e) {
                            decFail++;
                        }
                    }

                    // contact_number
                    String gc = g.getContact_number();
                    if (isLikelyHex(gc)) {
                        try {
                            String dec = mysqlAesDecryptHexToUtf8(gc, aesKey);
                            if (dec != null)
                                g.setContact_number(dec);
                        } catch (Exception e) {
                            decFail++;
                        }
                    }
                }
            }

            // 3) 평문 컬럼들 (cs_col_07/08/11 등)은 건드리지 않음
        }

        log.debug("[POST] after: size={} (decFail={} hashMismatch=0)", list.size(), decFail);
    }

    // HEX 판정 (짝수 길이 & [0-9a-fA-F]만)
    private boolean isLikelyHex(String s) {
        if (s == null)
            return false;
        int n = s.length();
        if (n < 2 || (n % 2) != 0)
            return false;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            boolean hex = (c >= '0' && c <= '9') ||
                    (c >= 'a' && c <= 'f') ||
                    (c >= 'A' && c <= 'F');
            if (!hex)
                return false;
        }
        return true;
    }

    private String mysqlAesDecryptHexToUtf8(String hex, String key) throws Exception {
        byte[] cipherBytes = hexStringToBytes(hex);
        javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/ECB/PKCS5Padding");
        javax.crypto.spec.SecretKeySpec sk = new javax.crypto.spec.SecretKeySpec(
                key.getBytes(java.nio.charset.StandardCharsets.UTF_8), "AES");
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, sk);
        byte[] plain = cipher.doFinal(cipherBytes);
        return new String(plain, java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] hexStringToBytes(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }

    /** VARBINARY 암호문(raw bytes)을 바로 복호화 */
    private String decryptBytesAES(byte[] rawCipher, String key) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        SecretKeySpec sk = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
        cipher.init(Cipher.DECRYPT_MODE, sk);
        byte[] plain = cipher.doFinal(rawCipher);
        return new String(plain, StandardCharsets.UTF_8);
    }

    private static boolean hashMatchesFlexible(String plain, Object stored) {
        if (plain == null || stored == null)
            return false;

        String storedAsBase64;
        if (stored instanceof byte[] bytes) {
            // DB가 RAW bytes로 저장된 경우: Base64로 맞춰서 비교(아래 계산도 Base64)
            storedAsBase64 = Base64.getEncoder().encodeToString(bytes);
        } else {
            storedAsBase64 = String.valueOf(stored).trim();
            // 만약 DB가 "hex"라면 여기서 감지해서 변환 필요.
            // 간단 감지: hex만으로 구성되고 길이가 64이면 hex로 보자.
            if (storedAsBase64.matches("^[0-9a-fA-F]{64}$")) {
                // hex -> bytes -> base64
                byte[] bytes = hexToBytes(storedAsBase64);
                storedAsBase64 = Base64.getEncoder().encodeToString(bytes);
            }
        }

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            String plainBase64 = Base64.getEncoder().encodeToString(digest);
            return plainBase64.equals(storedAsBase64);
        } catch (NoSuchAlgorithmException e) {
            return false;
        }
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            out[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return out;
    }

    /** 복호화 시도: 성공하면 평문, 실패하면 null */
    private String tryDecryptSafe(String ciphertext, String inst) {
        if (ciphertext == null || ciphertext.isBlank())
            return null;
        try {
            return aes.decryptECB(ciphertext);
        } catch (Exception e) {
            log.debug("[{}] decrypt fail: {}", inst, e.toString());
            return null;
        }
    }

    private static boolean hashMatches(String plain, byte[] stored) {
        if (plain == null || stored == null)
            return false;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(plain.getBytes(StandardCharsets.UTF_8));
            // 원시 바이트 동일 비교
            if (java.util.Arrays.equals(digest, stored))
                return true;

            // 혹시 DB에 base64 문자열이 BLOB로 들어간 특이 케이스도 커버
            String base64 = Base64.getEncoder().encodeToString(digest);
            String storedStr = new String(stored, StandardCharsets.UTF_8);
            return base64.equals(storedStr);
        } catch (NoSuchAlgorithmException e) {
            return false;
        }
    }

    private static String safeString(String s) {
        return s == null ? "" : s;
    }

    private String normalizeInternalReturnUrl(String raw) {
        String value = safeString(raw).trim();
        if (value.isEmpty()) {
            return "";
        }
        if (!value.startsWith("/") || value.startsWith("//")) {
            return "";
        }
        return value;
    }

    private static String mask(String s) {
        return (s == null || s.isEmpty()) ? "" : "****";
    }

    private static boolean matchesKeyword(CounselData row, String searchType, String keyword) {
        if (row == null)
            return false;
        if (keyword == null || keyword.isBlank())
            return true;

        final String kw = normalize(keyword);
        final String kwDigits = digits(keyword);

        try {
            switch (String.valueOf(searchType)) {
                case "patient":
                    // (가급적 실제 환자명 필드로 교체하세요)
                    return anyStringField(row, v -> contains(v, kw), f -> isNameLikeField(f))
                            || anyGuardian(row, g -> contains(g.getName(), kw));

                case "guardian":
                    return anyGuardian(row, g -> contains(g.getName(), kw));

                case "phone":
                    return anyStringField(row, v -> digits(v).contains(kwDigits), f -> isPhoneField(f))
                            || anyGuardian(row, g -> digits(g.getContact_number()).contains(kwDigits));

                case "counselor":
                    return anyStringField(row, v -> contains(v, kw), f -> isCounselorField(f));

                case "content":
                    return anyStringField(row, v -> contains(v, kw), f -> isContentField(f));

                default:
                    // 전체 문자열 필드 + 보호자 이름/전화 어느 하나라도 매칭되면 OK
                    return anyStringField(row, v -> contains(v, kw), f -> true)
                            || anyGuardian(row, g -> contains(g.getName(), kw) ||
                                    digits(g.getContact_number()).contains(kwDigits));
            }
        } catch (Exception e) {
            // 예비 필터 실패 시 실패-오픈 (리스트 날려먹지 않기)
            return true;
        }
    }
    // ===== 유틸 =====

    private static byte[] hashSHA256(String text) {
        try {
            var md = java.security.MessageDigest.getInstance("SHA-256");
            return md.digest(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 생성 실패", e);
        }
    }

    private static String safeDecrypt(AES128 aes, String ciphertext) {
        if (ciphertext == null || ciphertext.isBlank())
            return ciphertext;
        try {
            return aes.decryptECB(ciphertext);
        } catch (Exception e) {
            // 복호화 실패 시 원본 유지(로그만)
            log.warn("복호화 실패: {}", e.getMessage());
            return ciphertext;
        }
    }

    /** 이름 마스킹: 홍길동 → 홍*동 */
    private static String maskName(String name) {
        if (name == null || name.length() < 2)
            return name;
        if (name.length() == 2)
            return name.charAt(0) + "*";
        return name.charAt(0) + "*".repeat(name.length() - 2) + name.charAt(name.length() - 1);
    }

    /** 전화번호 마스킹: 010-1234-5678 → 010-****-5678 */
    private static String maskPhoneNumber(String num) {
        if (num == null)
            return null;
        // 매우 단순 마스킹(패턴 다양하면 정규식 보강)
        return num.replaceAll("(\\d{2,3})-(\\d{3,4})-(\\d{4})", "$1-****-$3");
    }

    // ---------- 헬퍼들 ----------

    private static boolean anyStringField(Object bean, Predicate<String> valueTest, Predicate<Field> fieldFilter) {
        for (Field f : bean.getClass().getDeclaredFields()) {
            if (f.getType() != String.class)
                continue;
            if (!fieldFilter.test(f))
                continue;
            f.setAccessible(true);
            try {
                String v = (String) f.get(bean);
                if (v != null && valueTest.test(v))
                    return true;
            } catch (IllegalAccessException ignored) {
            }
        }
        return false;
    }

    private static boolean anyGuardian(CounselData row, Predicate<Guardian> test) {
        List<Guardian> gl = row.getGuardians();
        if (gl == null)
            return false;
        for (Guardian g : gl) {
            if (g != null && test.test(g))
                return true;
        }
        return false;
    }

    private static String normalize(String s) {
        return s == null ? "" : s.toLowerCase().trim();
    }

    private static boolean contains(String src, String kw) {
        return src != null && normalize(src).contains(kw);
    }

    private static String digits(String s) {
        return s == null ? "" : s.replaceAll("\\D+", "");
    }

    // 필드명 휴리스틱 (필요에 맞게 보완하세요)
    private static boolean isPhoneField(Field f) {
        String n = f.getName().toLowerCase();
        return n.contains("phone") || n.contains("tel") || n.contains("contact") || n.contains("mobile")
                || n.contains("hp");
    }

    private static boolean isNameLikeField(Field f) {
        String n = f.getName().toLowerCase();
        return n.contains("name") || n.contains("patient");
    }

    private static boolean isCounselorField(Field f) {
        String n = f.getName().toLowerCase();
        return n.contains("counselor") || n.contains("manager") || n.contains("agent");
    }

    private static boolean isContentField(Field f) {
        String n = f.getName().toLowerCase();
        return n.contains("content") || n.contains("memo") || n.contains("note") || n.contains("desc");
    }

    private List<Map<String, Object>> toRowMaps(
            List<CounselData> list,
            List<Map<String, Object>> orderItems,
            String inst) {

        if (list == null || list.isEmpty())
            return List.of();

        // 안전: orderItems가 null이어도 최소한 cs_idx, 일부 기본 필드는 넣을 수 있게
        List<Map<String, Object>> cols = orderItems != null ? orderItems : List.of();
        Set<String> requestedDynamicColumns = extractRequestedDynamicColumns(cols);

        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (CounselData cd : list) {
            if (cd == null)
                continue;

            Map<String, Object> row = new LinkedHashMap<>();
            // 항상 필요한 키
            row.put("cs_idx", safeGet(cd, "cs_idx"));
            // BC(블랙컨슈머) 행 강조는 항목설정(선택 컬럼)과 무관하게 동작해야 하므로 항상 포함
            row.put("cs_col_10", safeGet(cd, "cs_col_10"));

            Map<String, String> dynamicValueMap = Collections.emptyMap();
            if (!requestedDynamicColumns.isEmpty()) {
                List<CounselDataEntry> entries = cd.getEntries();
                if (entries == null || entries.isEmpty()) {
                    try {
                        entries = cs.getEntriesByInstAndCsIdx(inst, cd.getCs_idx());
                    } catch (Exception ignore) {
                        entries = Collections.emptyList();
                    }
                }
                dynamicValueMap = buildDynamicValueMap(entries);
            }

            // 화면에서 선택된 컬럼만 넣기(직렬화 안전)
            for (Map<String, Object> col : cols) {
                if (col == null)
                    continue;
                String name = normalizeOrderColumnName(col);
                if (name == null || name.isBlank())
                    continue;

                String normalizedName = normalizeListColumnKey(name);
                if (requestedDynamicColumns.contains(normalizedName)) {
                    row.put(name, dynamicValueMap.getOrDefault(normalizedName, ""));
                    continue;
                }

                Object val = safeGet(cd, name); // 스네이크/카멜 대응
                // byte[], Blob 같은 건 날린다(직렬화 이슈 예방)
                if (val instanceof byte[])
                    continue;
                row.put(name, val == null ? "" : val);
            }

            // 보호자 배열(이미 postProcess에서 복호화/마스킹됨)
            List<Guardian> gs = cd.getGuardians();
            if (gs == null || gs.isEmpty()) {
                try {
                    gs = cs.getGuardiansById(inst, cd.getCs_idx());
                } catch (Exception ignore) {
                }
            }
            if (gs != null && !gs.isEmpty()) {
                List<Map<String, Object>> gmaps = new ArrayList<>(gs.size());
                for (Guardian g : gs) {
                    if (g == null)
                        continue;
                    String guardianName = nullToEmpty(g.getName());
                    String guardianPhone = nullToEmpty(g.getContact_number());
                    if (isLikelyHex(guardianName)) {
                        try {
                            String dec = mysqlAesDecryptHexToUtf8(guardianName, aesKey);
                            if (dec != null)
                                guardianName = dec;
                        } catch (Exception ignore) {
                        }
                    }
                    if (isLikelyHex(guardianPhone)) {
                        try {
                            String dec = mysqlAesDecryptHexToUtf8(guardianPhone, aesKey);
                            if (dec != null)
                                guardianPhone = dec;
                        } catch (Exception ignore) {
                        }
                    }
                    Map<String, Object> gm = new LinkedHashMap<>();
                    gm.put("name", guardianName);
                    gm.put("relationship", nullToEmpty(g.getRelationship()));
                    gm.put("contact_number", guardianPhone);
                    gmaps.add(gm);
                }
                row.put("guardians", gmaps);
            } else {
                row.put("guardians", List.of());
            }

            out.add(row);
        }
        return out;
    }

    private List<Map<String, Object>> buildListSettingInnerContentItems(
            String inst,
            List<Map<String, Object>> orderItems,
            Set<String> hiddenColumns) {
        List<Map<String, Object>> baseItems = filterListSettingItems(cs.getInnerContentItems(inst), hiddenColumns);
        Set<String> selectedColumns = extractSelectedColumns(orderItems);

        List<Map<String, Object>> dynamicCandidates = buildDynamicListSettingCandidates(inst);
        List<Map<String, Object>> merged = new ArrayList<>(baseItems);
        for (Map<String, Object> candidate : dynamicCandidates) {
            String columnName = normalizeOrderColumnName(candidate);
            String normalized = normalizeListColumnKey(columnName);
            if (normalized.isBlank()) {
                continue;
            }
            if (isHiddenListColumn(columnName, hiddenColumns) || selectedColumns.contains(normalized)) {
                continue;
            }
            merged.add(candidate);
        }
        return merged;
    }

    private List<Map<String, Object>> normalizeDynamicOrderItemComments(
            String inst,
            List<Map<String, Object>> orderItems) {
        if (orderItems == null || orderItems.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Integer, String> categoryNameMap = buildCategoryNameMap(inst);
        if (categoryNameMap.isEmpty()) {
            return orderItems;
        }

        List<Map<String, Object>> normalized = new ArrayList<>(orderItems.size());
        for (Map<String, Object> item : orderItems) {
            if (item == null) {
                continue;
            }
            Map<String, Object> copy = new LinkedHashMap<>(item);
            String columnName = normalizeListColumnKey(normalizeOrderColumnName(item));
            Integer categoryId = extractDynamicCategoryId(columnName);
            if (categoryId != null) {
                String comment = safeString(categoryNameMap.get(categoryId)).trim();
                if (!comment.isBlank()) {
                    copy.put("column_comment", comment);
                    copy.put("comment", comment);
                }
            }
            normalized.add(copy);
        }
        return normalized;
    }

    private List<Map<String, Object>> buildDynamicListSettingCandidates(String inst) {
        try {
            Map<String, Object> categoryDataMap = cs.getCategoryData(inst);
            Object raw = categoryDataMap == null ? null : categoryDataMap.get("categoryData");
            if (!(raw instanceof List<?> wrappers) || wrappers.isEmpty()) {
                return Collections.emptyList();
            }

            List<Map<String, Object>> items = new ArrayList<>();
            for (Object wrapperObj : wrappers) {
                if (!(wrapperObj instanceof Category1WithSubcategoriesAndOptions wrapper)) {
                    continue;
                }
                Category1 c1 = wrapper.getCategory1();
                if (c1 == null || c1.getCc_col_01() <= 0) {
                    continue;
                }
                String c1Name = safeString(c1.getCc_col_02()).trim();
                String columnName = "category_" + c1.getCc_col_01();
                String comment = c1Name.isBlank() ? columnName : c1Name;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("column_name", columnName);
                item.put("column_comment", comment);
                items.add(item);
            }
            return items;
        } catch (Exception e) {
            log.warn("[list-setting] dynamic field candidates load failed inst={}, err={}", inst, e.toString());
            return Collections.emptyList();
        }
    }

    private Map<Integer, String> buildCategoryNameMap(String inst) {
        try {
            Map<String, Object> categoryDataMap = cs.getCategoryData(inst);
            Object raw = categoryDataMap == null ? null : categoryDataMap.get("categoryData");
            if (!(raw instanceof List<?> wrappers) || wrappers.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<Integer, String> out = new LinkedHashMap<>();
            for (Object wrapperObj : wrappers) {
                if (!(wrapperObj instanceof Category1WithSubcategoriesAndOptions wrapper)) {
                    continue;
                }
                Category1 c1 = wrapper.getCategory1();
                if (c1 == null || c1.getCc_col_01() <= 0) {
                    continue;
                }
                String c1Name = safeString(c1.getCc_col_02()).trim();
                if (!c1Name.isBlank()) {
                    out.put(c1.getCc_col_01(), c1Name);
                }
            }
            return out;
        } catch (Exception e) {
            log.warn("[list-setting] category name map load failed inst={}, err={}", inst, e.toString());
            return Collections.emptyMap();
        }
    }

    private Integer extractDynamicCategoryId(String normalizedColumn) {
        if (normalizedColumn == null || normalizedColumn.isBlank()) {
            return null;
        }
        try {
            if (normalizedColumn.matches("^category_\\d+$")) {
                return Integer.valueOf(normalizedColumn.substring("category_".length()));
            }
            if (normalizedColumn.matches("^field_\\d+_\\d+$")) {
                String[] parts = normalizedColumn.split("_");
                if (parts.length >= 3) {
                    return Integer.valueOf(parts[1]);
                }
            }
        } catch (NumberFormatException ignore) {
            return null;
        }
        return null;
    }

    private Set<String> extractSelectedColumns(List<Map<String, Object>> items) {
        if (items == null || items.isEmpty()) {
            return Collections.emptySet();
        }
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (Map<String, Object> item : items) {
            String normalized = normalizeListColumnKey(normalizeOrderColumnName(item));
            if (!normalized.isBlank()) {
                out.add(normalized);
            }
        }
        return out;
    }

    private Set<String> extractRequestedDynamicColumns(List<Map<String, Object>> items) {
        if (items == null || items.isEmpty()) {
            return Collections.emptySet();
        }
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (Map<String, Object> item : items) {
            String normalized = normalizeListColumnKey(normalizeOrderColumnName(item));
            if (isDynamicListColumn(normalized)) {
                out.add(normalized);
            }
        }
        return out;
    }

    private boolean isDynamicListColumn(String key) {
        if (key == null) {
            return false;
        }
        return key.matches("^field_\\d+_\\d+$") || key.matches("^category_\\d+$");
    }

    private Map<String, String> buildDynamicValueMap(List<CounselDataEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, LinkedHashSet<String>> fieldValues = new LinkedHashMap<>();
        Map<String, LinkedHashSet<String>> categoryValues = new LinkedHashMap<>();
        for (CounselDataEntry entry : entries) {
            if (entry == null || entry.getCategory_id() <= 0) {
                continue;
            }
            String value = safeString(entry.getValue()).trim();
            if (value.isBlank()) {
                continue;
            }

            String categoryKey = "category_" + entry.getCategory_id();
            categoryValues.computeIfAbsent(categoryKey, k -> new LinkedHashSet<>()).add(value);

            if (entry.getSubcategory_id() > 0) {
                String fieldKey = "field_" + entry.getCategory_id() + "_" + entry.getSubcategory_id();
                fieldValues.computeIfAbsent(fieldKey, k -> new LinkedHashSet<>()).add(value);
            }
        }

        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, LinkedHashSet<String>> e : fieldValues.entrySet()) {
            out.put(e.getKey(), String.join(" / ", e.getValue()));
        }
        for (Map.Entry<String, LinkedHashSet<String>> e : categoryValues.entrySet()) {
            out.put(e.getKey(), String.join(" / ", e.getValue()));
        }
        return out;
    }

    private String normalizeOrderColumnName(Map<String, Object> col) {
        if (col == null)
            return null;
        Object raw = col.get("column_name");
        if (raw == null)
            raw = col.get("COLUMN_NAME");
        if (raw == null)
            raw = col.get("coulmn");
        if (raw == null)
            raw = col.get("COULMN");
        if (raw == null)
            return null;

        String name = String.valueOf(raw).trim();
        if (name.isEmpty() || "null".equalsIgnoreCase(name))
            return null;
        if (name.endsWith("[]"))
            name = name.substring(0, name.length() - 2);
        return name;
    }

    private Set<String> getHiddenListColumns() {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        out.add("cs_idx");
        out.add("cs_col_01_hash");
        out.add("created_at");
        out.add("updated_at");
        out.add("cs_col_35");
        out.add("__log_settings__");

        String raw = safeString(counselListHiddenColumnsRaw);
        if (!raw.isBlank()) {
            for (String token : raw.split(",")) {
                String normalized = normalizeListColumnKey(token);
                if (!normalized.isBlank()) {
                    out.add(normalized);
                }
            }
        }
        return out;
    }

    private List<Map<String, Object>> filterListSettingItems(List<Map<String, Object>> items,
            Set<String> hiddenColumns) {
        if (items == null || items.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> item : items) {
            if (item == null) {
                continue;
            }
            String columnName = normalizeOrderColumnName(item);
            if (isHiddenListColumn(columnName, hiddenColumns)) {
                continue;
            }
            filtered.add(item);
        }
        return filtered;
    }

    private boolean isHiddenListColumn(String columnName, Set<String> hiddenColumns) {
        String normalized = normalizeListColumnKey(columnName);
        if (normalized.isBlank()) {
            return true;
        }
        return hiddenColumns != null && hiddenColumns.contains(normalized);
    }

    private String normalizeListColumnKey(String columnName) {
        if (columnName == null) {
            return "";
        }
        String normalized = columnName.trim().toLowerCase(Locale.ROOT);
        if (normalized.endsWith("[]")) {
            normalized = normalized.substring(0, normalized.length() - 2);
        }
        return normalized;
    }

    private static Object safeGet(Object bean, String snakeName) {
        if (bean == null || snakeName == null || snakeName.isBlank())
            return null;

        String camel = snakeToCamel(snakeName);

        String capCamel = Character.toUpperCase(camel.charAt(0)) + camel.substring(1);
        String capSnake = Character.toUpperCase(snakeName.charAt(0)) + snakeName.substring(1);

        // 1) getXxx (camel) 시도: getCsCol01
        try {
            Method m = bean.getClass().getMethod("get" + capCamel);
            return m.invoke(bean);
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            return null;
        }

        // 2) isXxx (camel) 시도: isCsCol01 (boolean일 때)
        try {
            Method m = bean.getClass().getMethod("is" + capCamel);
            return m.invoke(bean);
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            return null;
        }

        // 3) getXxx (snake) 시도: ★ getCs_col_01 ← 지금 VO가 이 형태입니다!
        try {
            Method m = bean.getClass().getMethod("get" + capSnake);
            return m.invoke(bean);
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            return null;
        }

        // 4) isXxx (snake) 시도
        try {
            Method m = bean.getClass().getMethod("is" + capSnake);
            return m.invoke(bean);
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            return null;
        }

        // 5) BeanWrapper (둘 다)
        try {
            BeanWrapperImpl bw = new BeanWrapperImpl(bean);
            if (bw.isReadableProperty(camel))
                return bw.getPropertyValue(camel);
            if (bw.isReadableProperty(snakeName))
                return bw.getPropertyValue(snakeName);
        } catch (Exception ignored) {
        }

        // 6) 필드 직접 (private 포함)
        try {
            Field f = bean.getClass().getDeclaredField(snakeName);
            f.setAccessible(true);
            return f.get(bean);
        } catch (Exception ignored) {
        }
        try {
            Field f = bean.getClass().getDeclaredField(camel);
            f.setAccessible(true);
            return f.get(bean);
        } catch (Exception ignored) {
        }

        // 7) 혹시 Map이면 키로 직접
        if (bean instanceof Map<?, ?> m) {
            Object v = m.get(snakeName);
            return v != null ? v : m.get(camel);
        }
        return null;
    }

    private static String snakeToCamel(String s) {
        if (s == null || s.isEmpty())
            return "";
        String lower = s.toLowerCase(Locale.ROOT);
        Matcher matcher = Pattern.compile("_([a-z0-9])").matcher(lower);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            // 그룹 1을 대문자로 바꿔 치환
            matcher.appendReplacement(sb, matcher.group(1).toUpperCase(Locale.ROOT));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    // ──────────────────────────────────────────────────────────────
    // MediPlat 디자인 프리뷰 (점진 이식용)
    // templates/design/*.html 을 Thymeleaf 뷰로 렌더링.
    // CSS/JS 는 /assets/** 로 서빙되며 각 HTML 에서 th:href/th:src 로 참조.
    // ──────────────────────────────────────────────────────────────
    @GetMapping({ "design", "/design" })
    public String designIndex() {
        return "design/index";
    }

    // Legacy /design/* URL redirects → canonical paths.
    private static ModelAndView legacyDesignRedirect(String canonical, HttpServletRequest request) {
        String qs = request.getQueryString();
        return new ModelAndView("redirect:" + canonical + (qs != null && !qs.isBlank() ? "?" + qs : ""));
    }

    @GetMapping(value = { "design/counsel/list", "/design/counsel/list" })
    public ModelAndView legacyDesignCounselList(HttpServletRequest request) {
        return legacyDesignRedirect("/counsel/list", request);
    }

    @GetMapping(value = { "design/counsel/intake", "/design/counsel/intake" })
    public ModelAndView legacyDesignCounselIntake(HttpServletRequest request) {
        return legacyDesignRedirect("/counsel/intake", request);
    }

    @GetMapping(value = { "design/counsel/inpatient", "/design/counsel/inpatient" })
    public ModelAndView legacyDesignCounselInpatient(HttpServletRequest request) {
        return legacyDesignRedirect("/counsel/inpatient", request);
    }

    @GetMapping(value = { "design/counsel/log-settings", "/design/counsel/log-settings" })
    public ModelAndView legacyDesignCounselLogSettings(HttpServletRequest request) {
        return legacyDesignRedirect("/counsel/log-settings", request);
    }

    @GetMapping(value = { "design/notices", "/design/notices" })
    public ModelAndView legacyDesignNotices(HttpServletRequest request) {
        return legacyDesignRedirect("/notices", request);
    }

    @GetMapping(value = { "design/message", "/design/message" })
    public ModelAndView legacyDesignMessage(HttpServletRequest request) {
        return legacyDesignRedirect("/message", request);
    }

    @GetMapping(value = { "design/ward-status", "/design/ward-status" })
    public ModelAndView legacyDesignWardStatus(HttpServletRequest request) {
        return legacyDesignRedirect("/ward-status", request);
    }

    @GetMapping(value = { "design/user-management", "/design/user-management" })
    public ModelAndView legacyDesignUserManagement(HttpServletRequest request) {
        return legacyDesignRedirect("/users", request);
    }

    @GetMapping(value = { "design/role-management", "/design/role-management" })
    public ModelAndView legacyDesignRoleManagement(HttpServletRequest request) {
        return legacyDesignRedirect("/roles", request);
    }

    @GetMapping("api/me")
    @ResponseBody
    public Map<String, Object> getMe(HttpSession session) {
        Userdata u = session != null ? (Userdata) session.getAttribute("userInfo") : null;
        if (u == null) return Map.of();
        String inst = (String) session.getAttribute("inst");
        String instname = (String) session.getAttribute("instname");
        if (instname == null || instname.isBlank()) instname = safeString(u.getUs_col_05());
        String role = "";
        if (inst != null) {
            List<String> roleNames = cs.getUserRoleNames(inst, u.getUs_col_01());
            role = String.join(", ", roleNames);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name",     safeString(u.getUs_col_12()));
        result.put("id",       safeString(u.getUs_col_02()));
        result.put("userId",   u.getUs_col_01());
        result.put("email",    safeString(u.getUs_col_11()));
        result.put("phone",    safeString(u.getUs_col_10()));
        result.put("inst",     inst != null ? inst : "");
        result.put("instname", instname);
        result.put("role",     role);
        result.put("menuKeys", resolveAccessibleMenuKeys(u, inst));
        return result;
    }

    private List<String> resolveAccessibleMenuKeys(Userdata u, String inst) {
        if (u == null || inst == null) return null;
        String loginId = u.getUs_col_02();
        int col08 = u.getUs_col_08();
        // authority 0 = platform_admin, 1 = inst_admin → 전체 메뉴 허용
        if (col08 <= 1) {
            log.debug("[menuKeys] user={} inst={} col08={} → admin, returning all keys", loginId, inst, col08);
            try {
                return jdbcTemplate.queryForList(
                    "SELECT menu_key FROM csm.menu_master GROUP BY menu_key ORDER BY MIN(sort_order)",
                    String.class);
            } catch (Exception e) {
                log.warn("[menuKeys] menu_master query failed: {}", e.toString());
                return null;
            }
        }
        // 일반 사용자: 역할 권한 + 사용자 오버라이드 → menu_key 목록
        long userId = u.getUs_col_01();
        try {
            String safe = cs.sanitizeInstPublic(inst);
            Set<String> permCodes = permissionResolver.resolveUserPermissions(userId, safe);
            log.debug("[menuKeys] user={} inst={} col08={} permCodes={}", loginId, inst, col08, permCodes);
            if (permCodes.isEmpty()) return List.of();
            String placeholders = permCodes.stream().map(c -> "?").collect(Collectors.joining(","));
            List<String> keys = jdbcTemplate.queryForList(
                "SELECT menu_key FROM csm.permission_master"
                + " WHERE code IN (" + placeholders + ")"
                + " GROUP BY menu_key ORDER BY MIN(sort_order)",
                String.class, permCodes.toArray());
            log.debug("[menuKeys] user={} resolved menuKeys={}", loginId, keys);
            return keys;
        } catch (Exception e) {
            log.warn("[menuKeys] user={} inst={} exception → returning null: {}", loginId, inst, e.toString());
            return null;
        }
    }

    @GetMapping({"api/notices-popup", "/api/notices-popup"})
    @ResponseBody
    public List<Map<String, Object>> getNoticesPopup(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return List.of();
        if (isCoreInst(inst)) return List.of();

        String userId = resolveNoticeUserId(session);
        List<Map<String, Object>> notices = cs.listInstitutionNotices(inst, userId, 300);
        if (notices == null) return List.of();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> n : notices) {
            if (n == null) continue;
            String popupYn = String.valueOf(n.get("popup_yn"));
            String readYn = String.valueOf(n.get("read_yn"));
            if (!"Y".equalsIgnoreCase(popupYn)) continue;
            if ("Y".equalsIgnoreCase(readYn)) continue;
            Map<String, Object> view = new HashMap<>(n);
            view.put("pinned", "Y".equalsIgnoreCase(String.valueOf(n.get("pinned_yn"))));
            view.put("author", "본사");
            result.add(view);
        }
        return result;
    }

    private static String designStatusType(String status) {
        if (status == null || status.isBlank()) return "";
        if (status.contains("완료") || status.contains("예약")) return "done";
        if (status.contains("대기")) return "pending";
        return "";
    }

    @GetMapping({ "counsel/intake", "/counsel/intake" })
    @PreAuthorize("hasAuthority('COUNSEL_RESERVATION:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public ModelAndView designCounselIntake(
            @RequestParam(value = "reservationId", required = false) Long reservationId,
            HttpSession session) {
        ModelAndView mv = new ModelAndView();
        String inst = ensureInst(session);
        if (inst == null) return new ModelAndView("redirect:/login");

        List<CounselReservation> all = cs.listCounselReservations(inst, "ALL", 1000);
        if (all == null) all = Collections.emptyList();

        List<Map<String, Object>> rows = all.stream()
                .filter(Objects::nonNull)
                .map(r -> {
                    String norm = normalizeReservationStatusParam(r.getStatus(), false);
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id", r.getId());
                    m.put("name", safeString(r.getPatient_name()));
                    m.put("phone", safeString(r.getPatient_phone()));
                    m.put("guardian", safeString(r.getGuardian_name()));
                    m.put("time", safeString(r.getReserved_at()));
                    m.put("by", safeString(r.getCreated_by()));
                    m.put("prio", r.getPriority() != null ? r.getPriority() : 3);
                    m.put("status", switch (norm) {
                        case "COMPLETED" -> "입원상담 연계";
                        case "CANCELLED" -> "취소";
                        default -> "접수";
                    });
                    m.put("statusType", switch (norm) {
                        case "COMPLETED" -> "done";
                        case "CANCELLED" -> "cancel";
                        default -> "receive";
                    });
                    m.put("link", "COMPLETED".equals(norm) ? "입원상담" : "");
                    m.put("note", safeString(r.getCall_summary()));
                    m.put("inquiry", safeString(r.getInquiry()));
                    return m;
                })
                .collect(Collectors.toList());

        mv.addObject("rows", rows);
        mv.addObject("nowLocal", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        mv.addObject("selectedId", reservationId != null ? reservationId : 0L);
        mv.setViewName("design/consultation-intake");
        return mv;
    }

    @PostMapping({ "counsel/intake/save", "/counsel/intake/save" })
    @ResponseBody
    public Map<String, Object> designCounselIntakeSave(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam("patientName") String patientName,
            @RequestParam(value = "patientPhone", required = false) String patientPhone,
            @RequestParam(value = "guardianName", required = false) String guardianName,
            @RequestParam(value = "callSummary", required = false) String callSummary,
            @RequestParam(value = "inquiry", required = false) String inquiry,
            @RequestParam(value = "priority", defaultValue = "3") Integer priority,
            @RequestParam(value = "reservedAt", required = false) String reservedAt,
            @RequestParam(value = "status", defaultValue = "RESERVED") String status,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        try {
            CounselReservation reservation = new CounselReservation();
            reservation.setId(id);
            reservation.setPatient_name(patientName);
            reservation.setPatient_phone(patientPhone);
            reservation.setGuardian_name(guardianName);
            reservation.setCall_summary(callSummary);
            reservation.setInquiry(inquiry);
            reservation.setPriority(priority);
            String normalizedAt = safeString(reservedAt).trim();
            if (normalizedAt.isEmpty() && (id == null || id <= 0)) {
                normalizedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
            reservation.setReserved_at(normalizedAt);
            reservation.setStatus(normalizeReservationStatusParam(status, false));
            reservation.setCreated_by(resolveReservationActor(inst, session));
            long savedId = cs.saveCounselReservation(inst, reservation);
            Map<String, Object> ok = new java.util.LinkedHashMap<>();
            ok.put("ok", true);
            ok.put("id", savedId);
            return ok;
        } catch (IllegalArgumentException e) {
            return Map.of("ok", false, "error", e.getMessage());
        } catch (Exception e) {
            log.warn("[design/intake] save fail inst={}, err={}", inst, e.toString());
            return Map.of("ok", false, "error", "저장 중 오류가 발생했습니다.");
        }
    }

    @PostMapping({ "counsel/intake/status", "/counsel/intake/status" })
    @ResponseBody
    public Map<String, Object> designCounselIntakeStatus(
            @RequestParam("reservationId") Long reservationId,
            @RequestParam("status") String status,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        try {
            cs.updateCounselReservationStatus(inst, reservationId,
                    normalizeReservationStatusParam(status, false),
                    resolveReservationActor(inst, session));
            return Map.of("ok", true);
        } catch (Exception e) {
            log.warn("[design/intake] status fail inst={}, reservationId={}, err={}", inst, reservationId, e.toString());
            return Map.of("ok", false, "error", "상태 변경 중 오류가 발생했습니다.");
        }
    }

    @GetMapping({ "counsel/inpatient", "/counsel/inpatient" })
    @PreAuthorize("hasAuthority('COUNSEL:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public ModelAndView designCounselInpatient(
            @RequestParam(value = "cs_idx", required = false) Integer csIdx,
            @RequestParam(value = "reservationId", required = false) Long reservationId,
            HttpSession session) {
        ModelAndView mv = new ModelAndView();
        String inst = ensureInst(session);
        if (inst == null) return new ModelAndView("redirect:/login");
        Userdata currentUser = ensureUserInfo(session, inst);
        String actorName = resolveReservationActor(inst, session);

        CounselData data = null;
        List<Guardian> rawGuardians = Collections.emptyList();
        List<CounselLog> rawHistory = Collections.emptyList();
        CounselReservation reservation = null;

        if (csIdx != null && csIdx > 0) {
            data = cs.getCounselById(inst, csIdx);
            if (data != null) {
                String p = data.getCs_col_01();
                if (p != null && p.matches("(?i)^[0-9a-f]{32,}$")) {
                    try { data.setCs_col_01(mysqlAesDecryptHexToUtf8(p, aesKey)); } catch (Exception ignore) { data.setCs_col_01(""); }
                }
                rawGuardians = Optional.ofNullable(cs.getGuardiansById(inst, csIdx)).orElse(Collections.emptyList()).stream().filter(Objects::nonNull).toList();
                for (Guardian g : rawGuardians) {
                    String n = g.getName(); if (n != null && isLikelyHex(n)) { try { g.setName(mysqlAesDecryptHexToUtf8(n, aesKey)); } catch (Exception ignore) { g.setName(""); } }
                    String c = g.getContact_number(); if (c != null && isLikelyHex(c)) { try { g.setContact_number(mysqlAesDecryptHexToUtf8(c, aesKey)); } catch (Exception ignore) { g.setContact_number(""); } }
                }
                rawHistory = Optional.ofNullable(cs.getCounselLog(inst, csIdx)).orElse(Collections.emptyList());
            }
        }
        if (reservationId != null && reservationId > 0) {
            reservation = cs.getCounselReservationById(inst, reservationId);
            // touchOpenedAt removed: 30분 락 개념 삭제
        }

        Map<String, Object> categoryDataMap = Optional.ofNullable(cs.getCategoryData(inst))
                .orElse(Collections.emptyMap());
        @SuppressWarnings("unchecked")
        List<Category1WithSubcategoriesAndOptions> categoryData = (List<Category1WithSubcategoriesAndOptions>) categoryDataMap
                .getOrDefault("categoryData", Collections.emptyList());
        @SuppressWarnings("unchecked")
        Map<String, String> fieldTypeMapping = (Map<String, String>) categoryDataMap
                .getOrDefault("fieldTypeMapping", Collections.emptyMap());
        @SuppressWarnings("unchecked")
        Map<String, List<Category3>> fieldOptionsMapping = (Map<String, List<Category3>>) categoryDataMap
                .getOrDefault("fieldOptionsMapping", Collections.emptyMap());

        Map<String, String> valueMap = Collections.emptyMap();
        if (data != null && data.getCs_idx() > 0) {
            List<CounselDataEntry> entries = Optional.ofNullable(cs.getEntriesByInstAndCsIdx(inst, data.getCs_idx()))
                    .orElse(Collections.emptyList());
            data.setEntries(entries);
            valueMap = buildValueMap(data, categoryData, fieldTypeMapping, fieldOptionsMapping);
        }

        Counsel_phone cp = new Counsel_phone();
        cp.setInst(inst);
        List<Map<String, String>> phOptions = Optional.ofNullable(cs.selectPhone(cp)).orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .map(p -> {
                    String num = safeString(p.getPhone_num()).trim();
                    if (num.isEmpty()) return null;
                    String name = safeString(p.getPhone_name()).trim();
                    Map<String, String> m = new java.util.LinkedHashMap<>();
                    m.put("value", num);
                    m.put("text", "(" + (name.isEmpty() ? "미지정" : name) + ") " + num);
                    return m;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        SmsTemplate smsTemplateParam = new SmsTemplate();
        smsTemplateParam.setInst(inst);
        List<Map<String, String>> smsPhrases = Optional.ofNullable(ss.SelectTemplateView(smsTemplateParam))
                .orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .map(t -> {
                    Map<String, String> m = new java.util.LinkedHashMap<>();
                    m.put("id", String.valueOf(t.getId()));
                    m.put("title", safeString(t.getTitle()));
                    m.put("body", safeString(t.getTemplate()));
                    return m;
                })
                .collect(Collectors.toList());
        List<Map<String, String>> smsSignatures = Optional.ofNullable(cs.SelectCard(inst)).orElse(Collections.emptyList())
                .stream()
                .filter(Objects::nonNull)
                .map(c -> {
                    Map<String, String> m = new java.util.LinkedHashMap<>();
                    m.put("title", safeString(c.getTitle()));
                    m.put("body", safeString(c.getContent()));
                    return m;
                })
                .collect(Collectors.toList());

        Map<String, Object> pd = new java.util.LinkedHashMap<>();
        pd.put("csIdx",        data != null ? data.getCs_idx() : 0);
        pd.put("reservationId", reservationId != null ? reservationId : 0L);
        if (data != null) {
            pd.put("name",        safeString(data.getCs_col_01()));
            pd.put("gender",      safeString(data.getCs_col_02()));
            pd.put("birth",       safeString(data.getCs_col_03()));
            pd.put("age",         safeString(data.getCs_col_04()));
            pd.put("insurance",   safeString(data.getCs_col_05()));
            pd.put("damage",      safeString(data.getCs_col_06()));
            pd.put("location",    safeString(data.getCs_col_07()));
            pd.put("pathType",    safeString(data.getCs_col_08()));
            pd.put("lead",        safeString(data.getCs_col_09()));
            pd.put("bc",          safeString(data.getCs_col_10()));
            pd.put("condition",   safeString(data.getCs_col_11()));
            pd.put("counselDate", safeString(data.getCs_col_16()));
            pd.put("counselor",   resolveCounselorDisplayName(inst, safeString(data.getCs_col_17()), actorName, currentUser));
            pd.put("method",      safeString(data.getCs_col_18()));
            pd.put("result",         safeString(data.getCs_col_19()));
            pd.put("nonAdmitReason", safeString(data.getCs_col_20()));
            pd.put("admitDate",      safeString(data.getCs_col_21()));
            pd.put("note",        safeString(data.getCs_col_32()));
            pd.put("room",        safeString(data.getCs_col_38()));
            pd.put("category",    safeString(data.getCs_col_42()));
            pd.put("cs_col_22",   safeString(data.getCs_col_22()));
            pd.put("cs_col_23",   safeString(data.getCs_col_23()));
            pd.put("cs_col_24",   safeString(data.getCs_col_24()));
            pd.put("cs_col_25",   safeString(data.getCs_col_25()));
            pd.put("cs_col_26",   safeString(data.getCs_col_26()));
            pd.put("cs_col_27",   safeString(data.getCs_col_27()));
            pd.put("cs_col_28",   safeString(data.getCs_col_28()));
            pd.put("cs_col_29",   safeString(data.getCs_col_29()));
            pd.put("cs_col_30",   safeString(data.getCs_col_30()));
            pd.put("cs_col_31",   safeString(data.getCs_col_31()));
            pd.put("cs_col_33",   safeString(data.getCs_col_33()));
            pd.put("cs_col_34",   safeString(data.getCs_col_34()));
            pd.put("cs_col_35",   safeString(data.getCs_col_35()));
        } else {
            String preName = reservation != null ? safeString(reservation.getPatient_name()) : "";
            // Prefill 상담내용 with both 접수자 메모(call_summary) and 문의 내용(inquiry)
            // so the counselor sees both pieces of context up front. Each section is
            // included only when non-empty.
            String preNote = "";
            if (reservation != null) {
                String callSummary = safeString(reservation.getCall_summary()).trim();
                String inquiry = safeString(reservation.getInquiry()).trim();
                StringBuilder sb = new StringBuilder();
                if (!callSummary.isEmpty()) {
                    sb.append("[접수자 메모]\n").append(callSummary);
                }
                if (!inquiry.isEmpty()) {
                    if (sb.length() > 0) sb.append("\n\n");
                    sb.append("[문의 내용]\n").append(inquiry);
                }
                preNote = sb.toString();
            }
            for (String k : List.of("name","gender","birth","age","insurance","damage","location","pathType","lead","bc","condition","counselDate","counselor","method","result","admitDate","note","room","category",
                    "cs_col_22","cs_col_23","cs_col_24","cs_col_25","cs_col_26","cs_col_27","cs_col_28","cs_col_29","cs_col_30","cs_col_31","cs_col_33","cs_col_34","cs_col_35")) pd.put(k, "");
            pd.put("name", preName); pd.put("note", preNote);
            pd.put("counselDate", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        }

        List<Map<String, Object>> guardianList = new ArrayList<>();
        for (Guardian g : rawGuardians) {
            Map<String, Object> gm = new java.util.LinkedHashMap<>();
            gm.put("id", "g" + g.getId()); gm.put("name", safeString(g.getName()));
            gm.put("rel", safeString(g.getRelationship())); gm.put("phone", safeString(g.getContact_number()));
            guardianList.add(gm);
        }
        if (guardianList.isEmpty()) {
            Map<String, Object> gm = new java.util.LinkedHashMap<>();
            gm.put("id", "g1");
            gm.put("name", reservation != null ? safeString(reservation.getGuardian_name()) : "");
            gm.put("rel", ""); gm.put("phone", "");
            guardianList.add(gm);
        }

        List<Map<String, Object>> historyList = rawHistory.stream().filter(Objects::nonNull).map(h -> {
            Map<String, Object> hm = new java.util.LinkedHashMap<>();
            hm.put("id",     "h" + h.getIdx());
            hm.put("date",   h.getCounsel_at() != null ? h.getCounsel_at() : "");
            hm.put("author", safeString(h.getCounsel_name()));
            hm.put("method", safeString(h.getCounsel_method()));
            hm.put("result", safeString(h.getCounsel_result()));
            hm.put("note",   safeString(h.getCounsel_content()));
            hm.put("guardian", "");
            return hm;
        }).collect(Collectors.toList());

        int pdCsIdx = data != null ? data.getCs_idx() : 0;
        boolean pledgeExists = pdCsIdx > 0 && !cs.getAdmissionPledge(inst, pdCsIdx).isEmpty();

        mv.addObject("pd", pd);
        mv.addObject("guardianList", guardianList);
        mv.addObject("historyList", historyList);
        mv.addObject("pledgeExists", pledgeExists);
        mv.addObject("statusOptions", cs.getCounselStatusOptions(inst));
        mv.addObject("pathTypeOptions", cs.getCounselPathTypeOptions(inst));
        // Render dynamic fields from the category tables (SSOT). Their fieldKeys are
        // "field_<cat>_<sub>", which is exactly what save (parseDynamicEntries) and load
        // (buildValueMap) speak — so values round-trip on reload.
        //
        // The legacy __LOG_SETTINGS__ store is orphaned: saveLogSettings has had no caller
        // since the category-table refactor, yet stale rows linger for institutions
        // configured before it. Rendering from that store emits "ls_*" fieldKeys that
        // neither save nor load can match, so 상태 dynamic fields (배뇨/배변, 기저귀사용유무 등)
        // silently reset after 저장. Only fall back to it when the category tables are empty.
        String dynamicCatJson = toDynamicCategoryJson(categoryData, fieldTypeMapping);
        if (dynamicCatJson == null || dynamicCatJson.isBlank() || dynamicCatJson.equals("[]")) {
            String logSettingsJson = counselListService.getLogSettings(inst);
            if (logSettingsJson != null && !logSettingsJson.isBlank() && !logSettingsJson.equals("[]")) {
                dynamicCatJson = toLogSettingsDynamicJson(logSettingsJson);
            }
        }
        mv.addObject("dynamicCategoryJson", dynamicCatJson);
        mv.addObject("dynamicValueJson", toJsonOrEmptyObject(valueMap));
        mv.addObject("smsSenderOptions", phOptions);
        mv.addObject("smsPhrases", smsPhrases);
        mv.addObject("smsSignatures", smsSignatures);
        mv.addObject("today", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        mv.addObject("actor", actorName);
        Map<String, Boolean> featureStates = moduleFeatureService.getFeatureStateMap(inst);
        mv.addObject("moduleCounselAudioEnabled",
                Boolean.TRUE.equals(featureStates.get(ModuleFeatureService.FEATURE_COUNSEL_AUDIO)));
        mv.addObject("moduleCounselFileEnabled",
                Boolean.TRUE.equals(featureStates.get(ModuleFeatureService.FEATURE_COUNSEL_FILE)));
        mv.addObject("clovaSpeechConfigured", isClovaSpeechConfigured());
        mv.addObject("openAiConfigured", isOpenAiConfigured());
        mv.setViewName("design/inpatient-consultation");
        return mv;
    }

    @PostMapping({ "counsel/inpatient/save", "/counsel/inpatient/save" })
    @ResponseBody
    public Map<String, Object> designCounselInpatientSave(HttpServletRequest request, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        try {
            int csIdx = (int) parseLongSafely(request.getParameter("cs_idx"), 0L);
            CounselData counselData = buildCounselDataFromRequest(request, inst, true);
            final int savedIdx;
            if (csIdx > 0 && cs.getCounselById(inst, csIdx) != null) {
                counselData.setCs_idx(csIdx);
                transactionTemplate.executeWithoutResult(status -> {
                    cs.updateCounselData(counselData);
                    boolean hasDynamicFieldInput = request.getParameterMap().keySet().stream()
                            .anyMatch(k -> k != null && (k.startsWith("field_") || "dynamic_fields_present".equals(k)));
                    if (hasDynamicFieldInput) {
                        cs.deleteCounselDataEntriesByCsIdx(inst, csIdx);
                        for (CounselDataEntry entry : parseDynamicEntries(request, inst)) {
                            entry.setCs_idx((long) csIdx);
                            cs.insertCounselDataEntry(inst, entry);
                        }
                    }
                    cs.deleteGuardiansByCsIdx(inst, csIdx);
                    for (Guardian g : Optional.ofNullable(counselData.getGuardians()).orElse(Collections.emptyList())) {
                        g.setCs_idx((long) csIdx);
                        if (!isBlank(g.getName()) || !isBlank(g.getRelationship()) || !isBlank(g.getContact_number()))
                            cs.insertGuardian(inst, g);
                    }
                    saveCounselLogSnapshot(inst, csIdx, request);
                    if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
                        bindPendingCounselAudio(inst, csIdx, request);
                    }
                    if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
                        bindPendingCounselFiles(inst, csIdx, request);
                    }
                    long rid = parseLongSafely(request.getParameter("reservation_id"), 0L);
                    if (rid > 0) cs.linkReservationToCounsel(inst, rid, csIdx, resolveReservationActor(inst, session));
                });
                savedIdx = csIdx;
            } else {
                Integer newIdx = transactionTemplate.execute(status -> {
                    int idx = cs.insertCounselData(counselData);
                    if (idx <= 0) { status.setRollbackOnly(); return 0; }
                    for (CounselDataEntry entry : parseDynamicEntries(request, inst)) {
                        entry.setCs_idx((long) idx);
                        cs.insertCounselDataEntry(inst, entry);
                    }
                    for (Guardian g : Optional.ofNullable(counselData.getGuardians()).orElse(Collections.emptyList())) {
                        g.setCs_idx((long) idx);
                        if (!isBlank(g.getName()) || !isBlank(g.getRelationship()) || !isBlank(g.getContact_number()))
                            cs.insertGuardian(inst, g);
                    }
                    saveCounselLogSnapshot(inst, idx, request);
                    if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_AUDIO)) {
                        bindPendingCounselAudio(inst, idx, request);
                    }
                    if (isModuleEnabled(inst, ModuleFeatureService.FEATURE_COUNSEL_FILE)) {
                        bindPendingCounselFiles(inst, idx, request);
                    }
                    long rid = parseLongSafely(request.getParameter("reservation_id"), 0L);
                    if (rid > 0) cs.linkReservationToCounsel(inst, rid, idx, resolveReservationActor(inst, session));
                    return idx;
                });
                savedIdx = newIdx != null ? newIdx : 0;
            }
            if (savedIdx <= 0) return Map.of("ok", false, "error", "저장에 실패했습니다.");
            Map<String, Object> res = new java.util.LinkedHashMap<>();
            res.put("ok", true); res.put("csIdx", savedIdx);
            return res;
        } catch (IllegalArgumentException e) {
            return Map.of("ok", false, "error", e.getMessage());
        } catch (DuplicateKeyException e) {
            // The institution's table rejects a second journal for the same patient (unique key on the name hash).
            log.warn("[design/inpatient] duplicate journal inst={}, err={}", inst, e.getMostSpecificCause().getMessage());
            return Map.of("ok", false, "error",
                    "같은 이름의 환자 상담일지가 이미 있어 새로 저장할 수 없습니다. 상담 목록에서 기존 일지를 열어 수정해 주세요.");
        } catch (Exception e) {
            log.error("[design/inpatient] save fail inst={}", inst, e);
            return Map.of("ok", false, "error", "저장 중 오류가 발생했습니다.");
        }
    }

    /** Existing journals with the same patient name, so the user opens one instead of saving a duplicate. */
    @GetMapping({ "counsel/inpatient/lookup", "/counsel/inpatient/lookup" })
    @PreAuthorize("hasAuthority('COUNSEL:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    @ResponseBody
    public Map<String, Object> designCounselInpatientLookup(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "cs_idx", required = false, defaultValue = "0") int excludeCsIdx,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "items", List.of());
        String plain = safeString(name).trim();
        if (plain.isEmpty()) return Map.of("ok", true, "items", List.of());
        try {
            return Map.of("ok", true, "items", cs.findCounselsByNameHash(inst, hashSHA256(plain), excludeCsIdx, 5));
        } catch (Exception e) {
            log.warn("[design/inpatient] lookup fail inst={}", inst, e);
            return Map.of("ok", false, "items", List.of());
        }
    }

    @GetMapping({ "counsel/inpatient/heartbeat", "/counsel/inpatient/heartbeat" })
    @ResponseBody
    public Map<String, Object> designCounselInpatientHeartbeat(
            @RequestParam("reservationId") Long reservationId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false);
        try {
            if (reservationId > 0) cs.touchOpenedAt(inst, reservationId);
            return Map.of("ok", true);
        } catch (Exception e) {
            return Map.of("ok", false);
        }
    }

    @PostMapping({ "counsel/inpatient/release", "/counsel/inpatient/release" })
    @ResponseBody
    public Map<String, Object> designCounselInpatientRelease(
            @RequestParam("reservationId") Long reservationId,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false);
        try {
            if (reservationId > 0) cs.clearOpenedAt(inst, reservationId);
            return Map.of("ok", true);
        } catch (Exception e) {
            return Map.of("ok", false);
        }
    }

    @GetMapping({ "ward-status", "/ward-status" })
    public ModelAndView designWardStatus(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return new ModelAndView("redirect:/login");
        return new ModelAndView("design/ward-status");
    }

    @GetMapping({ "notices", "/notices" })
    @PreAuthorize("hasAuthority('NOTICE:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public String designNotices(Model model, HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return "redirect:/login";
        if (isCoreInst(inst)) {
            return "redirect:/core/notice";
        }

        String userId = resolveNoticeUserId(session);
        List<Map<String, Object>> rawNotices = cs.listInstitutionNotices(inst, userId, 500);
        List<Map<String, Object>> notices = new ArrayList<>(rawNotices.size());
        for (Map<String, Object> n : rawNotices) {
            if (n == null) continue;
            Map<String, Object> view = new HashMap<>(n);
            view.put("pinned", "Y".equalsIgnoreCase(String.valueOf(n.get("pinned_yn"))));
            view.put("author", "본사");
            notices.add(view);
        }
        long pinnedCount = notices.stream()
                .filter(n -> Boolean.TRUE.equals(n.get("pinned")))
                .count();
        long publishedCount = notices.stream()
                .filter(n -> !"DRAFT".equals(n.get("status")))
                .count();
        long draftCount = 0L;

        Userdata info = ensureUserInfo(session, inst);
        model.addAttribute("info", info);
        model.addAttribute("notices", notices);
        model.addAttribute("noticeCount", notices.size());
        model.addAttribute("pinnedCount", pinnedCount);
        model.addAttribute("publishedCount", publishedCount);
        model.addAttribute("draftCount", draftCount);
        model.addAttribute("canWrite", false);
        return "design/notices";
    }

    @PostMapping({ "notices/save", "/notices/save" })
    @ResponseBody
    @PreAuthorize("hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public Map<String, Object> designNoticesSave(
            HttpSession session,
            @RequestParam(value = "id", defaultValue = "0") long id,
            @RequestParam("title") String title,
            @RequestParam(value = "body", defaultValue = "") String body,
            @RequestParam(value = "pinned", defaultValue = "false") boolean pinned,
            @RequestParam(value = "status", defaultValue = "PUBLISHED") String status) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "msg", "세션 만료");
        Userdata info = ensureUserInfo(session, inst);
        String author = info != null ? safeString(info.getUs_col_12()) : "";
        try {
            long saved = cs.saveInstNotice(inst, id, title, body, pinned, author, status);
            return Map.of("ok", true, "id", saved);
        } catch (Exception e) {
            return Map.of("ok", false, "msg", e.getMessage());
        }
    }

    @PostMapping({ "notices/delete", "/notices/delete" })
    @ResponseBody
    @PreAuthorize("hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public Map<String, Object> designNoticesDelete(
            HttpSession session,
            @RequestParam("id") long id) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "msg", "세션 만료");
        try {
            cs.deleteInstNotice(inst, id);
            return Map.of("ok", true);
        } catch (Exception e) {
            return Map.of("ok", false, "msg", e.getMessage());
        }
    }

    @GetMapping({ "message", "/message", "message/sent", "/message/sent", "message/reservations", "/message/reservations", "message/signature", "/message/signature" })
    @PreAuthorize("hasAuthority('SMS:SEND') or hasAuthority('SMS:HISTORY_READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public String designMessage(
            HttpServletRequest request,
            HttpSession session,
            Model model,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "perPageNum", defaultValue = "20") int perPageNum) {
        String inst = ensureInst(session);
        if (inst == null) return "redirect:/login";

        String uri = request.getRequestURI();
        String mode;
        if (uri != null && uri.contains("/message/sent")) mode = "sent";
        else if (uri != null && uri.contains("/message/reservations")) mode = "reserved";
        else if (uri != null && uri.contains("/message/signature")) mode = "signature";
        else mode = "template";

        Criteria cri = new Criteria();
        cri.setInst(inst);
        cri.setPage(Math.max(page, 1));
        cri.setPerPageNum(Math.max(perPageNum, 1));
        cri.setKeyword(keyword);

        int totalCount = 0;
        if ("template".equals(mode)) {
            cri.setKeyword(keyword);
            totalCount = ss.SelectTemplateCnt(cri);
            model.addAttribute("smsTemplates", Optional.ofNullable(ss.SelectTemplate(cri)).orElseGet(Collections::emptyList));
        } else if ("signature".equals(mode)) {
            cri.setKeyword(keyword);
            model.addAttribute("cards", Optional.ofNullable(cs.SelectCardSearch(cri)).orElseGet(Collections::emptyList));
        } else {
            cri.setType(mode);
            totalCount = ss.smsCnt(cri);
            model.addAttribute("smsHistory", Optional.ofNullable(ss.selectTransmissionHistory(cri)).orElseGet(Collections::emptyList));
        }

        model.addAttribute("messageMode", mode);
        model.addAttribute("keyword", keyword);
        model.addAttribute("totalCount", totalCount);
        model.addAttribute("sentCount", ss.countTransmissionHistoryByType(inst, "sent"));
        model.addAttribute("reservedCount", ss.countTransmissionHistoryByType(inst, "reserved"));
        model.addAttribute("templateCount", ss.SelectTemplateCnt(templateCountCriteria(inst)));
        return "design/message-management";
    }

    @GetMapping({ "counsel/log-settings", "/counsel/log-settings" })
    @PreAuthorize("hasAuthority('COUNSEL_LOG:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public ModelAndView designCounselLogSettings(HttpSession session) {
        ModelAndView mv = new ModelAndView("design/consultation-log-settings");
        String inst = ensureInst(session);
        if (inst == null) return new ModelAndView("redirect:/login");
        try {
            Map<String, Object> categoryData = cs.getCategoryData(inst);
            @SuppressWarnings("unchecked")
            List<Category1WithSubcategoriesAndOptions> items =
                (List<Category1WithSubcategoriesAndOptions>) categoryData.get("categoryData");
            mv.addObject("settingsJson", categoryTreeToLogSettingsJson(items));
        } catch (Exception e) {
            log.warn("[counsel/log-settings] load fail inst={}: {}", inst, e.toString());
            mv.addObject("settingsJson", "[]");
        }
        return mv;
    }

    @GetMapping({ "admin/counsel/log-settings", "/admin/counsel/log-settings" })
    public ModelAndView legacyCounselLogSettings(HttpServletRequest request) {
        return legacyDesignRedirect("/counsel/log-settings", request);
    }

    @PostMapping({
            "admin/counsel/log-settings/save", "/admin/counsel/log-settings/save",
            "counsel/log-settings/save", "/counsel/log-settings/save"
    })
    @ResponseBody
    public Map<String, Object> designCounselLogSettingsSave(
            @RequestBody List<Map<String, Object>> items,
            HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return Map.of("ok", false, "error", "로그인이 필요합니다.");
        try {
            // 기존 카테고리 전체 삭제 후 재삽입
            List<Category1> existing = cs.selectCategory1(inst);
            for (Category1 c1 : Optional.ofNullable(existing).orElse(Collections.emptyList())) {
                cs.deleteCategory(inst, "parent", c1.getCc_col_01());
            }
            for (Map<String, Object> item : Optional.ofNullable(items).orElse(Collections.emptyList())) {
                String itemName = safeString((String) item.get("name"));
                if (itemName.isBlank()) continue;
                Category1 c1 = cs.insertCategory1(inst, itemName);
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> values = (List<Map<String, Object>>) item.get("values");
                for (Map<String, Object> value : Optional.ofNullable(values).orElse(Collections.emptyList())) {
                    String valName = safeString((String) value.get("name"));
                    if (valName.isBlank()) continue;
                    List<String> kinds = toKindList(value.get("kind"));
                    int chk = kinds.contains("checkbox") ? 1 : 0;
                    int rad = kinds.contains("radio")    ? 1 : 0;
                    int txt = kinds.contains("text")     ? 1 : 0;
                    int sel = kinds.contains("select")   ? 1 : 0;
                    Category2 c2 = cs.insertCategory2(inst, c1.getCc_col_01(), valName, chk, rad, txt, sel);
                    if (sel == 1) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> opts = (List<Map<String, Object>>) value.get("options");
                        List<String> optNames = Optional.ofNullable(opts).orElse(Collections.emptyList())
                            .stream()
                            .map(o -> safeString((String) o.get("name")).trim())
                            .filter(n -> !n.isBlank())
                            .toList();
                        if (!optNames.isEmpty()) cs.insertCategory3(inst, c2.getCc_col_01(), null, optNames);
                    }
                }
            }
            return Map.of("ok", true);
        } catch (Exception e) {
            log.error("[design/log-settings] save fail inst={}", inst, e);
            return Map.of("ok", false, "error", "저장 실패");
        }
    }

    private String categoryTreeToLogSettingsJson(List<Category1WithSubcategoriesAndOptions> items) throws Exception {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Category1WithSubcategoriesAndOptions c1w : Optional.ofNullable(items).orElse(Collections.emptyList())) {
            if (c1w == null || c1w.getCategory1() == null) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", c1w.getCategory1().getCc_col_02());
            List<Map<String, Object>> values = new ArrayList<>();
            for (Category2WithOptions c2w : Optional.ofNullable(c1w.getSubcategories()).orElse(Collections.emptyList())) {
                if (c2w == null || c2w.getCategory2() == null) continue;
                Category2 c2 = c2w.getCategory2();
                List<String> kinds = new ArrayList<>();
                if (c2.getCc_col_04() == 1) kinds.add("checkbox");
                if (c2.getCc_col_05() == 1) kinds.add("radio");
                if (c2.getCc_col_06() == 1) kinds.add("text");
                if (c2.getCc_col_07() == 1) kinds.add("select");
                if (kinds.isEmpty()) kinds.add("text");
                List<Map<String, Object>> options = new ArrayList<>();
                for (Category3 opt : Optional.ofNullable(c2w.getOptions()).orElse(Collections.emptyList())) {
                    if (opt == null) continue;
                    List<String> optNames = opt.getCc_col_03();
                    if (optNames == null || optNames.isEmpty()) {
                        String fallback = opt.getCc_col_02();
                        if (fallback != null && !fallback.isBlank()) optNames = List.of(fallback);
                        else continue;
                    }
                    for (String optName : optNames) {
                        if (optName != null && !optName.isBlank()) {
                            options.add(Map.of("name", optName.trim()));
                        }
                    }
                }
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("name", c2.getCc_col_02());
                value.put("kind", kinds.size() == 1 ? kinds.get(0) : kinds);
                value.put("options", options);
                values.add(value);
            }
            item.put("values", values);
            result.add(item);
        }
        return objectMapper.writeValueAsString(result);
    }

    @SuppressWarnings("unchecked")
    private List<String> toKindList(Object raw) {
        if (raw instanceof List) return (List<String>) raw;
        if (raw instanceof String s && !s.isBlank()) return List.of(s);
        return Collections.emptyList();
    }

    /**
     * Split a possibly comma-joined option label ("a,b,c") into individual,
     * trimmed, non-blank labels. Package-private for regression tests.
     */
    static List<String> splitOptionLabels(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return out;
        }
        for (String piece : raw.split(",")) {
            String p = piece.trim();
            if (!p.isEmpty()) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * Build the flat option list for a dynamic select/checkbox/radio field.
     * Iterates each Category3's already-split cc_col_03 list (never the joined
     * CSV from getCc_col_03AsString) and defensively re-splits, so "a,b,c"
     * renders as separate options instead of one collapsed row. Falls back to
     * cc_col_02 when an option has no cc_col_03 value; excludes the field's own
     * label. Package-private for regression tests.
     */
    static List<String> buildSelectOptions(List<Category3> opts, String fieldLabel) {
        String label = safeString(fieldLabel).trim();
        List<String> out = new ArrayList<>();
        for (Category3 opt : Optional.ofNullable(opts).orElse(Collections.emptyList())) {
            if (opt == null) {
                continue;
            }
            List<String> raw = Optional.ofNullable(opt.getCc_col_03()).orElse(Collections.emptyList());
            if (raw.isEmpty()) {
                raw = splitOptionLabels(safeString(opt.getCc_col_02()));
            }
            for (String entry : raw) {
                for (String piece : splitOptionLabels(entry)) {
                    if (!piece.equals(label)) {
                        out.add(piece);
                    }
                }
            }
        }
        return out;
    }

    private String toDynamicCategoryJson(
            List<Category1WithSubcategoriesAndOptions> categoryData,
            Map<String, String> fieldTypeMapping) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Category1WithSubcategoriesAndOptions c1Wrap : Optional.ofNullable(categoryData).orElse(Collections.emptyList())) {
            if (c1Wrap == null || c1Wrap.getCategory1() == null) {
                continue;
            }
            Category1 c1 = c1Wrap.getCategory1();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c1.getCc_col_01());
            item.put("name", safeString(c1.getCc_col_02()));

            List<Map<String, Object>> values = new ArrayList<>();
            for (Category2WithOptions c2Wrap : Optional.ofNullable(c1Wrap.getSubcategories()).orElse(Collections.emptyList())) {
                if (c2Wrap == null || c2Wrap.getCategory2() == null) {
                    continue;
                }
                Category2 c2 = c2Wrap.getCategory2();
                String fieldKey = "field_" + c1.getCc_col_01() + "_" + c2.getCc_col_01();
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("id", c2.getCc_col_01());
                value.put("name", safeString(c2.getCc_col_02()));
                value.put("fieldKey", fieldKey);
                value.put("kind", fieldTypeMapping == null ? "" : safeString(fieldTypeMapping.get(fieldKey)));

                value.put("options", buildSelectOptions(c2Wrap.getOptions(), c2.getCc_col_02()));
                values.add(value);
            }
            item.put("values", values);
            rows.add(item);
        }
        try {
            return objectMapper.writeValueAsString(rows);
        } catch (Exception e) {
            log.warn("[design/inpatient] dynamic category json fail: {}", e.toString());
            return "[]";
        }
    }

    // package-private for PageControllerDynamicFieldKeyTest (round-trip fieldKey contract).
    @SuppressWarnings("unchecked")
    String toLogSettingsDynamicJson(String logSettingsJson) {
        try {
            List<Map<String, Object>> source = objectMapper.readValue(logSettingsJson, List.class);
            List<Map<String, Object>> rows = new ArrayList<>();
            int itemIdx = 0;
            for (Map<String, Object> srcItem : Optional.ofNullable(source).orElse(Collections.emptyList())) {
                if (srcItem == null) continue;
                String itemName = safeString((String) srcItem.get("name"));
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", "ls_item_" + itemIdx);
                item.put("name", itemName);

                List<Map<String, Object>> values = new ArrayList<>();
                List<Map<String, Object>> srcValues = (List<Map<String, Object>>) srcItem.get("values");
                int valIdx = 0;
                for (Map<String, Object> srcVal : Optional.ofNullable(srcValues).orElse(Collections.emptyList())) {
                    if (srcVal == null) continue;
                    String valName = safeString((String) srcVal.get("name"));
                    String fieldKey = "ls_" + slugify(itemName) + "_" + slugify(valName);
                    Map<String, Object> value = new LinkedHashMap<>();
                    value.put("id", "ls_val_" + itemIdx + "_" + valIdx);
                    value.put("name", valName);
                    value.put("fieldKey", fieldKey);
                    Object rawKind = srcVal.get("kind");
                    value.put("kind", rawKind instanceof List ? rawKind : safeString((String) rawKind));

                    List<String> options = new ArrayList<>();
                    List<Map<String, Object>> srcOptions = (List<Map<String, Object>>) srcVal.get("options");
                    for (Map<String, Object> opt : Optional.ofNullable(srcOptions).orElse(Collections.emptyList())) {
                        if (opt == null) continue;
                        // a single option name may itself be a comma-joined CSV ("a,b,c") — split it
                        options.addAll(splitOptionLabels(safeString((String) opt.get("name"))));
                    }
                    value.put("options", options);
                    values.add(value);
                    valIdx++;
                }
                item.put("values", values);
                rows.add(item);
                itemIdx++;
            }
            return objectMapper.writeValueAsString(rows);
        } catch (Exception e) {
            log.warn("[design/inpatient] log-settings dynamic json fail: {}", e.toString());
            return "[]";
        }
    }

    private String slugify(String name) {
        if (name == null) return "";
        return name.trim().toLowerCase()
                .replaceAll("[\\s]+", "_")
                .replaceAll("[^a-z0-9_\\uAC00-\\uD7A3\\u3040-\\u30FF\\u4E00-\\u9FFF]", "")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
    }

    private String toJsonOrEmptyObject(Map<String, String> valueMap) {
        try {
            return objectMapper.writeValueAsString(Optional.ofNullable(valueMap).orElse(Collections.emptyMap()));
        } catch (Exception e) {
            log.warn("[design/inpatient] dynamic value json fail: {}", e.toString());
            return "{}";
        }
    }

    @GetMapping({ "users", "/users" })
    @PreAuthorize("hasAuthority('USER:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public ModelAndView designUserManagement(HttpSession session) {
        ModelAndView mv = new ModelAndView("design/user-management");
        String inst = ensureInst(session);
        if (inst == null) return new ModelAndView("redirect:/login");
        try {
            List<Userdata> users = cs.listUsersByInst(inst);
            List<Map<String, Object>> list = users.stream().map(u -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id",         String.valueOf(u.getUs_col_01()));
                m.put("name",       safeString(u.getUs_col_12()));
                m.put("initial",    safeString(u.getUs_col_12()).length() > 0
                                        ? safeString(u.getUs_col_12()).substring(0, 1) : "?");
                m.put("employeeId", safeString(u.getUs_col_02()));
                m.put("dept",       safeString(u.getUs_col_13()));
                m.put("rank",       safeString(u.getUs_col_14()));
                m.put("role",       mapUserRole(u.getUs_col_08()));
                m.put("email",      safeString(u.getUs_col_11()));
                m.put("phone",      safeString(u.getUs_col_10()));
                m.put("status",     mapUserStatus(safeString(u.getUs_col_07()), u.getUs_col_09()));
                m.put("color",      userNameToColor(safeString(u.getUs_col_12())));
                m.put("perms",      List.of());
                return m;
            }).collect(Collectors.toList());
            mv.addObject("usersJson", objectMapper.writeValueAsString(list));
        } catch (Exception e) {
            log.error("[design/user-management] load fail inst={}", inst, e);
            mv.addObject("usersJson", "[]");
        }
        return mv;
    }

    private String mapUserRole(int auth) {
        return switch (auth) {
            case 0  -> "super";
            case 1  -> "admin";
            default -> "staff";
        };
    }

    private String mapUserStatus(String col07, int col09) {
        if (col09 == 2) return "off";
        return "y".equalsIgnoreCase(col07) ? "active" : "off";
    }

    private static final String[] USER_COLORS = {
        "#10b981","#ec4899","#f59e0b","#14b8a6","#0ea5e9","#8b5cf6","#f43f5e","#84cc16"
    };
    private String userNameToColor(String name) {
        if (name == null || name.isEmpty()) return USER_COLORS[0];
        return USER_COLORS[Math.abs(name.hashCode()) % USER_COLORS.length];
    }

    @GetMapping({ "roles", "/roles" })
    @PreAuthorize("hasAuthority('ROLE:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public String designRoleManagement() {
        return "design/role-management";
    }

    @GetMapping(value = { "design/access-management", "/design/access-management" })
    public ModelAndView legacyDesignAccessManagement(HttpServletRequest request) {
        return legacyDesignRedirect("/access", request);
    }

    @GetMapping({ "access", "/access" })
    @PreAuthorize("hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public ModelAndView designAccessManagement(HttpSession session) {
        String inst = ensureInst(session);
        if (inst == null) return new ModelAndView("redirect:/login");
        return new ModelAndView("design/access-management");
    }

    @GetMapping({ "faq-manage", "/faq-manage" })
    @PreAuthorize("hasAuthority('FAQ:READ') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN')")
    public String faqManagement() {
        return "design/faq-management";
    }

    @GetMapping({ "chat", "/chat" })
    public String chatPage(
            @RequestParam(value = "inst", required = false) String inst,
            @RequestParam(value = "t", required = false) String token,
            org.springframework.ui.Model model) {

        // Tolerate a token mistakenly supplied via ?inst=<token>: treat it as a token.
        String effectiveToken = token;
        if ((effectiveToken == null || effectiveToken.isBlank())
                && inst != null && !inst.isBlank()) {
            String maybe = inst.trim();
            String fromToken = chatTokenService.resolveInst(maybe);
            if (fromToken != null) {
                return "redirect:/chat?t=" + maybe;
            }
            // Legacy inst code → resolve and redirect to canonical token URL.
            String sanitized = maybe.replaceAll("[^A-Za-z0-9_]", "");
            if (!sanitized.isEmpty()) {
                String canonical = cs.resolveInst(sanitized);
                if (canonical != null) {
                    String tk = chatTokenService.getOrCreateToken(canonical);
                    if (tk != null) {
                        return "redirect:/chat?t=" + tk;
                    }
                }
            }
        }

        // Resolve display name from token (never expose the inst code in the page).
        String instName = "";
        if (effectiveToken != null && !effectiveToken.isBlank()) {
            String canonicalInst = chatTokenService.resolveInst(effectiveToken.trim());
            if (canonicalInst != null) {
                instName = chatTokenService.getInstName(canonicalInst);
            }
        }
        model.addAttribute("instName", instName);
        return "design/chat-page";
    }

    @GetMapping({ "chat-admin", "/chat-admin" })
    @PreAuthorize("hasAuthority('CHAT:ADMIN') or hasRole('INST_ADMIN') or hasRole('PLATFORM_ADMIN') or hasRole('COUNSELOR')")
    public String chatAdmin(jakarta.servlet.http.HttpSession session, org.springframework.ui.Model model) {
        Object v = session.getAttribute("inst");
        String inst = v == null ? "" : v.toString().replaceAll("[^A-Za-z0-9_]", "");
        String chatToken = inst.isEmpty() ? "" :
                java.util.Optional.ofNullable(chatTokenService.getOrCreateToken(inst)).orElse("");
        model.addAttribute("chatToken", chatToken);
        return "design/chat-admin";
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private String decodeEntryValue(Object v) {
        if (v == null)
            return null;
        if (v instanceof String s)
            return s; // TEXT는 평문 그대로
        if (v instanceof byte[] b) {
            return new String(b, java.nio.charset.StandardCharsets.UTF_8);
        }
        if (v instanceof java.sql.Blob blob) {
            try {
                byte[] b = blob.getBytes(1L, (int) blob.length());
                return new String(b, java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception ignore) {
                return null;
            } finally {
                try {
                    blob.free();
                } catch (Exception ignore) {
                }
            }
        }
        return String.valueOf(v);
    }
}
